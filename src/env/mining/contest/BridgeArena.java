package mining.contest;

import cartago.*;
import java.nio.file.*;
import java.util.*;

/** Caso controlado da ponte: descobrir, transmitir, decidir e entregar são eventos distintos. */
public class BridgeArena extends Artifact {
    private int x=1,y=2,step=0,delivered=0,received=0,accepted=0,rejected=0,duplicates=0,decisions=0;
    private boolean ground=true,cargo=false;
    private String output;
    private final Set<String> correlations=new HashSet<>();
    private final List<Map<String,Object>> trace=new ArrayList<>();
    @OPERATION public void init(String output) { this.output=output; }
    private void collector() {
        if(!getCurrentOpAgentId().getAgentName().equals("collector")) throw new IllegalStateException("Operação reservada ao coletor");
    }
    private void event(String kind,Map<String,Object> data) {
        Map<String,Object> item=new LinkedHashMap<>();item.put("step",step);item.put("event",kind);item.putAll(data);trace.add(item);
    }
    @OPERATION public void discover(OpFeedbackParam<String> result) {
        if(!getCurrentOpAgentId().getAgentName().equals("scout"))throw new IllegalStateException("Observador inválido");
        // O explorador está em (4,1); o minério em (4,2) está em sua visão local.
        if(!ground)throw new IllegalStateException("Minério indisponível");
        result.set("discovery(ponte1,ore1,4,2,0,c1)");event("discovery",Map.of("x",4,"y",2,"observer","scout"));
    }
    @OPERATION public void envelope(String game,String resource,int tx,int ty,int seen,String correlation,OpFeedbackParam<Boolean> ok) {
        collector();received++;
        String reason;
        if(!game.equals("ponte1"))reason="wrong_match";
        else if(seen>step || step-seen>5)reason="stale";
        else if(tx<0 || tx>=6 || ty<0 || ty>=4)reason="bounds";
        else if(correlations.contains(correlation)) {reason="duplicate";duplicates++;}
        else {reason="accepted";correlations.add(correlation);accepted++;}
        boolean valid=reason.equals("accepted");if(!valid)rejected++;
        event("receipt",Map.of("correlation",correlation,"resource",resource,"reason",reason));ok.set(valid);
    }
    @OPERATION public void decision(int tx,int ty) {collector();decisions++;event("decision",Map.of("x",tx,"y",ty));}
    @OPERATION public void position(OpFeedbackParam<Integer> px,OpFeedbackParam<Integer> py) {collector();px.set(x);py.set(y);}
    @OPERATION public void move(String direction) {
        collector();int nx=x,ny=y;
        switch(direction){case "east"->nx++;case "west"->nx--;case "north"->ny--;case "south"->ny++;default->throw new IllegalArgumentException(direction);}
        if(nx<0||nx>=6||ny<0||ny>=4)throw new IllegalStateException("Fora do mapa");
        x=nx;y=ny;step++;event("move",Map.of("x",x,"y",y));
    }
    @OPERATION public void collect() {
        collector();if(!ground||cargo||x!=4||y!=2)throw new IllegalStateException("Coleta sem minério percebido no destino");
        ground=false;cargo=true;step++;event("pick",Map.of("ore","ore1"));
    }
    @OPERATION public void deposit() {
        collector();if(!cargo||x!=1||y!=1)throw new IllegalStateException("Entrega sem carga no depósito");
        cargo=false;delivered++;step++;event("delivery",Map.of("ore","ore1","value",1));
    }
    @OPERATION public void waitTick() {collector();step++;event("wait",Map.of());}
    @OPERATION public void closeCase() throws Exception {
        collector();
        if((ground?1:0)+(cargo?1:0)+delivered!=1 || delivered>1)throw new IllegalStateException("Conservação violada");
        Map<String,Object> result=new LinkedHashMap<>();result.put("received",received);result.put("accepted",accepted);result.put("rejected",rejected);result.put("duplicates",duplicates);
        result.put("decisions",decisions);result.put("delivered",delivered);result.put("actions",step);result.put("trace",trace);
        Files.writeString(Path.of(output),Json.of(result));System.out.println("BRIDGE|COMPLETE|delivered="+delivered);
    }
}
