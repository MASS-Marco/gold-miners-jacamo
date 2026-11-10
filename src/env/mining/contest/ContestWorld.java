package mining.contest;

import cartago.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.lang.management.ManagementFactory;
import java.util.*;

/** Artefato do ambiente e quadro de equipe. O acesso identifica o autor pela sessão CArtAgO. */
public class ContestWorld extends Artifact {
    private record Match(String id,ContestModel.Config config,int left,int right) { }
    private static final class Task {
        final int id,ore,owner,x,y,deadline;
        boolean active=true;
        Task(int id,int ore,int owner,int x,int y,int deadline) {
            this.id=id;this.ore=ore;this.owner=owner;this.x=x;this.y=y;this.deadline=deadline;
        }
    }
    private final List<Match> matches=new ArrayList<>();
    private final List<Map<Integer,ContestModel.Cell>> boards=List.of(new TreeMap<>(),new TreeMap<>());
    private final Map<Integer,Task> tasks=new LinkedHashMap<>();
    private final TeamInstitution[] institutions=new TeamInstitution[2];
    private final int[] boardCalls=new int[2], sharedCells=new int[2], reservations=new int[2],
            refusals=new int[2], expirations=new int[2], cancellations=new int[2];
    private final long[] packetBytes=new long[2];
    private final int[] target=new int[8],overlaps=new int[2];
    private final Set<Integer> finished=new HashSet<>();
    private ContestModel world;
    private int index=-1,nextTask=1;
    private BufferedWriter events,results;
    private long started,cpuStarted;
    private final com.sun.management.OperatingSystemMXBean cpu=(com.sun.management.OperatingSystemMXBean)ManagementFactory.getOperatingSystemMXBean();

    @OPERATION public void init(String campaign,String output) throws Exception {
        List<String> lines=Files.readAllLines(Path.of(campaign),StandardCharsets.UTF_8);
        for(String line:lines.subList(1,lines.size())) if(!line.isBlank()) {
            String[] p=line.split(",");
            if(p.length!=12) throw new IllegalArgumentException("Campanha deve ter 12 colunas: "+line);
            var config=new ContestModel.Config(p[1],Long.parseLong(p[2]),Integer.parseInt(p[3]),Integer.parseInt(p[4]),
                Double.parseDouble(p[7]),Double.parseDouble(p[8]),Boolean.parseBoolean(p[9]),Boolean.parseBoolean(p[10]));
            matches.add(new Match(p[0],config,Integer.parseInt(p[5]),Integer.parseInt(p[6])));
        }
        if(matches.isEmpty()) throw new IllegalArgumentException("Campanha vazia");
        Path dir=Path.of(output); Files.createDirectories(dir);
        events=Files.newBufferedWriter(dir.resolve("events.jsonl"),StandardCharsets.UTF_8);
        results=Files.newBufferedWriter(dir.resolve("matches.jsonl"),StandardCharsets.UTF_8);
        nextMatch();
    }
    private int id() {
        String name=getCurrentOpAgentId().getAgentName();
        if(!name.matches("m[0-7]")) throw new IllegalArgumentException("Agente não participante: "+name);
        return Integer.parseInt(name.substring(1));
    }
    private int strategy(int id) { return id<4?matches.get(index).left():matches.get(index).right(); }
    private boolean ended() { return index>=matches.size(); }
    @GUARD public boolean ready(int id) { return ended() || world.actor()==id; }
    private void nextMatch() throws Exception {
        for(int i=0;i<2;i++) if(institutions[i]!=null) { institutions[i].close();institutions[i]=null; }
        index++;
        if(ended()) { events.close(); results.close(); return; }
        world=new ContestModel(matches.get(index).config()); nextTask=1; tasks.clear(); boards.forEach(Map::clear);
        for(int[] a:List.of(boardCalls,sharedCells,reservations,refusals,expirations,cancellations)) Arrays.fill(a,0);
        Arrays.fill(packetBytes,0);
        Arrays.fill(target,0);Arrays.fill(overlaps,0);
        for(int t=0;t<2;t++) if(strategy(t*4)==2) institutions[t]=new TeamInstitution(t);
        started=System.nanoTime(); cpuStarted=cpu.getProcessCpuTime();
        event("start",-1,Map.of("map",world.config.map(),"seed",world.config.seed(),"left",strategy(0),"right",strategy(4)));
    }
    @OPERATION public void sense(OpFeedbackParam<String> packet) throws Exception {
        int id=id(); await("ready",id);
        if(ended()) { packet.set("done"); return; }
        expireTasks();
        List<ContestModel.Cell> local=world.perceive(id);
        Collection<ContestModel.Cell> knowledge=local;
        int team=id/4;
        if(strategy(id)>0) {
            boardCalls[team]++;
            for(var c:local) { boards.get(team).put(c.x()*world.height+c.y(),c); sharedCells[team]++; }
            knowledge=boards.get(team).values();
            for(Task t:tasks.values()) if(t.active && t.owner/4==team && (world.cargo[t.owner]==null || world.cargo[t.owner].id()!=t.ore)) {
                ContestModel.Cell c=boards.get(team).get(t.x*world.height+t.y);
                if(c!=null && c.ore()!=t.ore) cancel(t,"observed_unavailable");
            }
        }
        StringJoiner cells=new StringJoiner(",","[","]");
        for(var c:knowledge) cells.add("c("+c.x()+","+c.y()+","+(c.wall()?1:0)+","+c.ore()+","+c.value()+","+c.team()+","+c.stamp()+","+
            jason.asSyntax.ASSyntax.createString(c.mark()==null?"":c.mark())+")");
        StringJoiner deps=new StringJoiner(",","[","]");
        for(int[] d:world.depots) deps.add("d("+d[0]+","+d[1]+")");
        StringJoiner claims=new StringJoiner(",","[","]");
        if(strategy(id)>0) for(Task t:tasks.values()) if(t.active && t.owner/4==team)
            claims.add("r("+t.ore+","+t.owner+","+t.deadline+")");
        var carry=world.cargo[id];
        String value="p("+index+","+world.round+","+world.config.seed()+","+id+","+strategy(id)+","+world.width+","+world.height+","+
            world.x[id]+","+world.y[id]+","+(carry==null?0:carry.id())+","+deps+","+cells+","+claims+")";
        packetBytes[team]+=value.getBytes(StandardCharsets.UTF_8).length;
        packet.set(value);
    }
    @OPERATION public void reserve(int ore,OpFeedbackParam<Boolean> accepted) throws Exception {
        int id=id(); requireTurn(id);
        target[id]=ore;
        if(ore>0) for(int mate=id/4*4;mate<id/4*4+4;mate++) if(mate!=id && target[mate]==ore && world.cargo[mate]==null) {
            overlaps[id/4]++;break;
        }
        if(strategy(id)==0 || ore==0) { accepted.set(true); return; }
        boardCalls[id/4]++;
        for(Task t:tasks.values()) if(t.active && t.owner/4==id/4 && t.ore==ore) {
            boolean ok=t.owner==id; if(!ok) refusals[id/4]++; accepted.set(ok); return;
        }
        ContestModel.Cell cell=boards.get(id/4).values().stream().filter(c->c.ore()==ore).findFirst().orElse(null);
        if(cell==null) { refusals[id/4]++; accepted.set(false); return; }
        for(Task t:tasks.values()) if(t.active && t.owner==id) cancel(t,"changed_target");
        Task task=new Task(nextTask++,ore,id,cell.x(),cell.y(),world.round+50);
        tasks.put(task.id,task); reservations[id/4]++;
        if(institutions[id/4]!=null) institutions[id/4].accept(task.id,id);
        event("reserved",id,Map.of("task",task.id,"ore",ore,"deadline",task.deadline));
        accepted.set(true);
    }
    private void requireTurn(int id) {
        if(ended() || world.actor()!=id) throw new IllegalStateException("Operação fora do turno");
    }
    private void expireTasks() throws Exception {
        for(Task t:tasks.values()) if(t.active && world.round>=t.deadline) {
            if(institutions[t.owner/4]!=null) institutions[t.owner/4].expire(t.id);
            expirations[t.owner/4]++;
            event("expired",t.owner,Map.of("task",t.id,"norm",normState(t)));
            cancel(t,"expired");
        }
    }
    private String normState(Task task) { return institutions[task.owner/4]==null?"none":institutions[task.owner/4].state(task.id); }
    private void cancel(Task task,String reason) throws Exception {
        task.active=false;
        if(institutions[task.owner/4]!=null) institutions[task.owner/4].cancel(task.id);
        if(!reason.equals("expired")) cancellations[task.owner/4]++;
        event("released",task.owner,Map.of("task",task.id,"reason",reason,"norm",normState(task)));
    }
    @OPERATION public void act(String action) throws Exception {
        int id=id(); requireTurn(id);
        int fromX=world.x[id],fromY=world.y[id];
        var r=world.act(id,action);
        if(world.cargo[id]!=null || r.deliveredId()>0) target[id]=0;
        event("action",id,Map.of("action",action,"ok",r.success(),"reason",r.reason(),"x0",fromX,"y0",fromY,
            "x",world.x[id],"y",world.y[id],"ore",r.deliveredId(),"value",r.value()));
        if(r.deliveredId()>0) {
            Task t=tasks.values().stream().filter(k->k.ore==r.deliveredId() && k.owner==id).reduce((a,b)->b).orElse(null);
            if(t!=null) {
                if(institutions[id/4]!=null) institutions[id/4].delivered(t.id,id);
                t.active=false;
                event("mission_delivery",id,Map.of("task",t.id,"ore",r.deliveredId(),"norm",normState(t)));
            }
        }
        world.advance();
        if(world.done()) { saveMatch(); nextMatch(); }
    }
    private void saveMatch() throws Exception {
        world.assertConservation();
        Map<String,Object> result=new LinkedHashMap<>();
        result.put("id",matches.get(index).id());result.put("map",world.config.map());result.put("seed",world.config.seed());
        result.put("rounds",world.config.rounds());result.put("goal",world.config.goal());
        result.put("failure",world.config.failure());result.put("omission",world.config.omission());
        result.put("rich",world.config.rich());result.put("multiple_depots",world.config.multipleDepots());
        result.put("generated_items",world.generated);result.put("generated_value",world.generatedValue);
        result.put("wall_seconds",(System.nanoTime()-started)/1e9);result.put("cpu_seconds",(cpu.getProcessCpuTime()-cpuStarted)/1e9);
        List<Map<String,Object>> teams=new ArrayList<>();
        for(int t=0;t<2;t++) {
            Map<String,Object> v=new LinkedHashMap<>();v.put("side",t==0?"left":"right");v.put("strategy","S"+strategy(t*4));
            v.put("value",world.score[t]);v.put("items",world.items[t]);v.put("actions",world.actions[t]);
            v.put("failures",world.failures[t]);v.put("waits",world.skips[t]);v.put("first_goal_round",world.firstGoal[t]);
            v.put("board_calls",boardCalls[t]);v.put("published_cells",sharedCells[t]);v.put("packet_bytes",packetBytes[t]);
            v.put("reservations",reservations[t]);v.put("refusals",refusals[t]);v.put("expired",expirations[t]);v.put("cancelled",cancellations[t]);
            v.put("target_overlaps",overlaps[t]);
            if(institutions[t]!=null) { v.put("norms",institutions[t].counts());v.put("moise_commitments",institutions[t].commitments);v.put("moise_achievements",institutions[t].achievements); }
            teams.add(v);
        }
        result.put("teams",teams);result.put("conservation","ok");
        results.write(Json.of(result));results.newLine();results.flush();events.flush();
        System.out.println("CONTEST|MATCH|"+matches.get(index).id()+"|"+world.score[0]+":"+world.score[1]);
    }
    private void event(String type,int id,Map<String,Object> data) throws IOException {
        Map<String,Object> e=new LinkedHashMap<>();e.put("match",matches.get(index).id());e.put("round",world.round);
        e.put("turn",world.turn);e.put("agent",id);e.put("type",type);e.putAll(data);
        events.write(Json.of(e));events.newLine();
    }
    @OPERATION public void finish(OpFeedbackParam<Boolean> last) {
        if(!ended()) throw new IllegalStateException("Campanha ainda ativa");
        finished.add(id());last.set(finished.size()==8);
        if(finished.size()==8) System.out.println("CONTEST|COMPLETE|matches="+matches.size());
    }
}
