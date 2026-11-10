package mining.contest;

import java.util.*;

/** Regras do mundo. Nenhuma estratégia consulta este objeto diretamente. */
public final class ContestModel {
    public static final int AGENTS = 8;
    public record Config(String map, long seed, int rounds, int goal, double failure,
                         double omission, boolean rich, boolean multipleDepots) { }
    public record Ore(int id, int value) { }
    public record Cell(int x, int y, boolean wall, int ore, int value, int team, int stamp, String mark) { }
    public record Result(boolean success, String reason, int deliveredId, int value) { }
    public final Config config;
    public final int width = 15, height = 13;
    public final boolean[][] wall = new boolean[width][height];
    public final Ore[][] ground = new Ore[width][height];
    public final String[][] marks = new String[width][height];
    public final int[] x = new int[AGENTS], y = new int[AGENTS];
    public final Ore[] cargo = new Ore[AGENTS];
    public final List<int[]> depots = new ArrayList<>();
    public final int[] score = new int[2], items = new int[2], actions = new int[2],
            failures = new int[2], skips = new int[2], firstGoal = {-1,-1};
    public final Set<Integer> deposited = new HashSet<>();
    public int round = 0, turn = 0, generated = 0, generatedValue = 0;
    private final int[] order = new int[AGENTS];
    private int nextOre = 1;

    public ContestModel(Config config) {
        this.config = config;
        depots.add(new int[]{7,6});
        if (config.multipleDepots()) { depots.add(new int[]{3,6}); depots.add(new int[]{11,6}); }
        for (int i=0;i<4;i++) {
            x[i] = 1+i%2; y[i] = 2+(i/2)*8;
            x[i+4] = width-1-x[i]; y[i+4] = y[i];
        }
        Random rng = new Random(mix(config.seed(), 11));
        if (config.map().equals("gargalos")) {
            for (int yy=0;yy<height;yy++) if (yy!=3 && yy!=6 && yy!=9) {
                wall[5][yy]=true; wall[9][yy]=true;
            }
        } else if (!config.map().equals("aberto") && !config.map().equals("disputa")) {
            throw new IllegalArgumentException("Mapa desconhecido: "+config.map());
        }
        // Pequenos obstáculos simétricos, com as duas faixas de circulação preservadas.
        for (int xx=3;xx<7;xx++) for (int yy=1;yy<height-1;yy++)
            if (yy!=3 && yy!=6 && yy!=9 && rng.nextDouble()<0.07) {
                wall[xx][yy]=true; wall[width-1-xx][yy]=true;
            }
        for (int[] d:depots) wall[d[0]][d[1]]=false;
        List<int[]> slots = new ArrayList<>();
        for (int xx=0;xx<width;xx++) for (int yy=0;yy<height;yy++)
            if (!wall[xx][yy] && !depot(xx,yy) && occupant(xx,yy)<0) slots.add(new int[]{xx,yy});
        Collections.shuffle(slots,rng);
        if (config.map().equals("disputa")) slots.sort(Comparator.comparingInt(p->Math.abs(p[0]-7)));
        for (int i=0;i<36;i++) place(slots.get(i)[0],slots.get(i)[1],valueFor(nextOre));
        reorder();
        assertConservation();
    }

    public static long mix(long seed, long key) {
        long z=seed+0x9e3779b97f4a7c15L*(key+1);
        z=(z^(z>>>30))*0xbf58476d1ce4e5b9L;
        z=(z^(z>>>27))*0x94d049bb133111ebL;
        return z^(z>>>31);
    }
    private double noise(long channel, int id, int xx, int yy) {
        long key=channel*1_000_003L+round*10007L+id*1009L+xx*31L+yy;
        return (mix(config.seed(),key)>>>11)*0x1.0p-53;
    }
    private int valueFor(int id) { return config.rich() && id%3==0 ? 3 : 1; }
    public void place(int xx,int yy,int value) {
        if (ground[xx][yy]!=null || wall[xx][yy] || depot(xx,yy)) throw new IllegalStateException("Posição inválida de minério");
        ground[xx][yy]=new Ore(nextOre++,value); generated++; generatedValue+=value;
    }
    public boolean inside(int xx,int yy) { return xx>=0 && yy>=0 && xx<width && yy<height; }
    public boolean depot(int xx,int yy) {
        return depots.stream().anyMatch(d->d[0]==xx && d[1]==yy);
    }
    public int occupant(int xx,int yy) {
        for(int i=0;i<AGENTS;i++) if(x[i]==xx && y[i]==yy) return i;
        return -1;
    }
    public int actor() { return order[turn]; }
    public boolean done() { return round>=config.rounds(); }
    public List<Cell> perceive(int id) {
        List<Cell> cells=new ArrayList<>();
        for(int xx=x[id]-1;xx<=x[id]+1;xx++) for(int yy=y[id]-1;yy<=y[id]+1;yy++) {
            if(!inside(xx,yy)) continue;
            if((xx!=x[id] || yy!=y[id]) && noise(23,id,xx,yy)<config.omission()) continue;
            Ore ore=ground[xx][yy]; int other=occupant(xx,yy);
            cells.add(new Cell(xx,yy,wall[xx][yy],ore==null?0:ore.id(),ore==null?0:ore.value(),other<0?-1:other/4,round*8+turn,marks[xx][yy]));
        }
        return cells;
    }
    public Result act(int id,String action) {
        if(done() || actor()!=id) throw new IllegalStateException("Ação fora do turno");
        int team=id/4; actions[team]++;
        Result result;
        if(action.equals("skip")) { skips[team]++; result=new Result(true,"wait",0,0); }
        else if(noise(71,id,0,0)<config.failure()) result=new Result(false,"random_failure",0,0);
        else result=apply(id,action);
        if(!result.success()) failures[team]++;
        if(firstGoal[team]<0 && score[team]>=config.goal()) firstGoal[team]=round+1;
        assertConservation();
        return result;
    }
    private Result apply(int id,String a) {
        int dx=0,dy=0;
        switch(a) {
            case "north" -> dy=-1;
            case "south" -> dy=1;
            case "east" -> dx=1;
            case "west" -> dx=-1;
            case "pick" -> {
                if(cargo[id]!=null || ground[x[id]][y[id]]==null) return new Result(false,"pick_precondition",0,0);
                cargo[id]=ground[x[id]][y[id]]; ground[x[id]][y[id]]=null;
                return new Result(true,"picked",0,0);
            }
            case "drop" -> {
                if(cargo[id]==null) return new Result(false,"empty",0,0);
                Ore ore=cargo[id];
                if(depot(x[id],y[id])) {
                    if(!deposited.add(ore.id())) throw new IllegalStateException("Depósito duplicado");
                    cargo[id]=null; score[id/4]+=ore.value(); items[id/4]++;
                    return new Result(true,"delivered",ore.id(),ore.value());
                }
                if(ground[x[id]][y[id]]!=null) return new Result(false,"occupied_by_ore",0,0);
                ground[x[id]][y[id]]=ore; cargo[id]=null;
                return new Result(true,"released",0,0);
            }
            case "unmark" -> { marks[x[id]][y[id]]=null; return new Result(true,"unmarked",0,0); }
            default -> {
                if(a.startsWith("mark:") && a.substring(5).length()<=5) {
                    marks[x[id]][y[id]]=a.substring(5); return new Result(true,"marked",0,0);
                }
                return new Result(false,"unknown_action",0,0);
            }
        }
        int xx=x[id]+dx, yy=y[id]+dy;
        if(!inside(xx,yy) || wall[xx][yy] || occupant(xx,yy)>=0) return new Result(false,"blocked",0,0);
        if(depot(xx,yy) && cargo[id]==null) return new Result(false,"depot_requires_cargo",0,0);
        x[id]=xx; y[id]=yy;
        return new Result(true,"moved",0,0);
    }
    public void advance() {
        if(++turn<AGENTS) return;
        turn=0; round++;
        if(!done() && round%20==0) {
            // Uma tentativa em posição fixada pela semente: sem sorteios dependentes da estratégia.
            Random r=new Random(mix(config.seed(),30000L+round));
            int xx=r.nextInt(width), yy=r.nextInt(height);
            if(!wall[xx][yy] && !depot(xx,yy) && ground[xx][yy]==null && occupant(xx,yy)<0)
                place(xx,yy,valueFor(nextOre));
        }
        reorder();
    }
    private void reorder() {
        for(int i=0;i<AGENTS;i++) order[i]=i;
        Random r=new Random(mix(config.seed(),10000L+round));
        for(int i=AGENTS-1;i>0;i--) { int j=r.nextInt(i+1),t=order[i]; order[i]=order[j]; order[j]=t; }
    }
    public void assertConservation() {
        Set<Integer> ids=new HashSet<>(deposited); int value=score[0]+score[1];
        for(Ore[] col:ground) for(Ore ore:col) if(ore!=null) {
            if(!ids.add(ore.id())) throw new IllegalStateException("Minério duplicado no chão"); value+=ore.value();
        }
        for(Ore ore:cargo) if(ore!=null) {
            if(!ids.add(ore.id())) throw new IllegalStateException("Carga duplicada"); value+=ore.value();
        }
        if(ids.size()!=generated || value!=generatedValue) throw new IllegalStateException("Conservação violada");
        for(int a=0;a<AGENTS;a++) for(int b=a+1;b<AGENTS;b++)
            if(x[a]==x[b] && y[a]==y[b]) throw new IllegalStateException("Colisão entre agentes");
    }
}
