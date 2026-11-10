package mining.contest;

import java.nio.file.*;
import java.io.*;
import java.util.*;
import jason.asSyntax.*;
import moise.oe.*;
import moise.os.OS;
import npl.*;
import npl.parser.nplp;

/** Organização Moise e interpretação NPL ligadas a eventos confirmados do mundo. */
public final class TeamInstitution implements AutoCloseable {
    private static OS specification;
    public final OE organisation;
    public final GroupInstance group;
    public final NPLInterpreter norms=new NPLInterpreter();
    private final Map<Integer,SchemeInstance> schemes=new LinkedHashMap<>();
    private final Map<Integer,NormInstance> instances=new LinkedHashMap<>();
    private final Map<Integer,Integer> owners=new HashMap<>();
    public int commitments, achievements, cancellations;

    public TeamInstitution(int team) throws Exception {
        if(specification==null) specification=OS.loadOSFromURI(Path.of("src/org/gold-miners.xml").toAbsolutePath().toUri().toString());
        if(specification==null) throw new IllegalStateException("Especificação Moise não carregada");
        organisation=new OE(new GoalInstance(specification.getFS().findGoal("delivered"),null),specification);
        group=organisation.addGroup("team_"+team,"team");
        for(int i=team*4;i<team*4+4;i++) organisation.addAgent(name(i)).adoptRole("miner",group);
        organisation.getAgent(name(team*4)).adoptRole("coordinator",group);
        if(!group.isWellFormed()) throw new IllegalStateException(group.wellFormedStatus());
        // Transições síncronas: verifyNorms avança o estado, sem relógio de parede.
        var normativeAgent=new jason.asSemantics.Agent();
        normativeAgent.setConsiderToAddMIForThisAgent(false);
        normativeAgent.initAg();
        norms.setAg(normativeAgent);
        norms.setStateManager(new StateTransitions(norms));
        norms.init();
        NormativeProgram program=new NormativeProgram();
        try(Reader reader=Files.newBufferedReader(Path.of("src/org/delivery.npl"))) {
            new nplp(reader).program(program,null);
        }
        norms.loadNP(program.getRoot());
    }
    public static String name(int id) { return "m"+id; }
    private Literal literal(String value) throws Exception { return ASSyntax.parseLiteral(value); }
    private void add(String value) throws Exception { norms.addFact(literal(value)); }
    private void remove(String value) throws Exception { norms.removeFact(literal(value)); }
    public void accept(int task,int owner) throws Exception {
        OEAgent agent=organisation.getAgent(name(owner));
        if(agent==null || agent.playsRole("miner",group)==null) throw new IllegalStateException("Papel não autorizado");
        SchemeInstance scheme=organisation.startScheme("task_"+task,"delivery");
        scheme.addResponsibleGroup(group);
        agent.commitToMission("haul",scheme);
        if(!scheme.isWellFormed()) throw new IllegalStateException(scheme.wellFormedStatus());
        schemes.put(task,scheme); owners.put(task,owner); commitments++;
        add("assigned("+name(owner)+",t"+task+")"); add("valid(t"+task+")");
        Collection<NormInstance> created=norms.verifyNorms();
        if(created.size()!=1) throw new IllegalStateException("Uma tarefa deve criar exatamente uma obrigação: "+created);
        instances.put(task,created.iterator().next());
    }
    public void delivered(int task,int owner) throws Exception {
        if(!Objects.equals(owners.get(task),owner)) throw new IllegalStateException("Autor da entrega divergente");
        add("delivered("+name(owner)+",t"+task+")"); norms.verifyNorms();
        SchemeInstance scheme=schemes.get(task);
        if(scheme!=null) {
            scheme.getGoal("delivered").setAchieved(organisation.getAgent(name(owner)));
            if(!scheme.getGoal("delivered").isSatisfied()) throw new IllegalStateException("Meta Moise não satisfeita");
            achievements++;
            organisation.getAgent(name(owner)).removeMission("haul",scheme);
            organisation.finishScheme(scheme); schemes.remove(task);
        }
    }
    public void expire(int task) throws Exception { add("expired(t"+task+")"); norms.verifyNorms(); }
    public void cancel(int task) throws Exception {
        NormInstance active=norms.getActiveObligations().stream().filter(n->n.getAim().toString().endsWith(",t"+task+")")).findFirst().orElse(null);
        remove("valid(t"+task+")"); norms.verifyNorms();
        if(active!=null) instances.put(task,active);
        SchemeInstance scheme=schemes.remove(task);
        if(scheme!=null) { organisation.abortScheme(scheme); cancellations++; }
    }
    public String state(int task) {
        String t="t"+task;
        for(NormInstance n:norms.getFulfilledObligations()) if(n.getAim().toString().endsWith(","+t+")")) return "fulfilled";
        for(NormInstance n:norms.getUnFulfilledObligations()) if(n.getAim().toString().endsWith(","+t+")")) return "unfulfilled";
        for(NormInstance n:norms.getActiveObligations()) if(n.getAim().toString().endsWith(","+t+")")) return "active";
        return instances.containsKey(task) && instances.get(task).getState()==NormInstance.State.inactive ? "inactive" : "unknown";
    }
    public Map<String,Integer> counts() {
        Map<String,Integer> counts=new LinkedHashMap<>();
        for(String state:List.of("active","fulfilled","unfulfilled","inactive","unknown")) counts.put(state,0);
        for(int task:instances.keySet()) counts.merge(state(task),1,Integer::sum);
        return counts;
    }
    @Override public void close() { norms.stop(); }
}
