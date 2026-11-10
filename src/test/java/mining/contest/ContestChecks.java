package mining.contest;

import java.util.*;

/** Verificações de invariantes, isolamento perceptivo e estados normativos. */
public final class ContestChecks {
    private static int checks;
    private static void check(boolean condition,String name) {
        if(!condition) throw new AssertionError(name);
        checks++;System.out.println("CHECK|"+name);
    }
    private static ContestModel model() { return new ContestModel(new ContestModel.Config("aberto",123,100,8,0,0,false,false)); }
    private static void turn(ContestModel m,int id) { while(m.actor()!=id) m.advance(); }
    public static void main(String[] args) throws Exception {
        ContestModel m=model();
        check(m.generated==36,"36 minérios iniciais");
        for(int i=0;i<8;i++) {
            int id=i;var cells=m.perceive(id);
            check(cells.size()<=9 && cells.stream().allMatch(c->Math.abs(c.x()-m.x[id])<=1 && Math.abs(c.y()-m.y[id])<=1),"percepção local "+id);
        }
        turn(m,0);int xx=m.x[0],yy=m.y[0];
        if(m.ground[xx][yy]==null)m.place(xx,yy,1);
        int resource=m.ground[xx][yy].id();
        check(m.act(0,"pick").success() && m.cargo[0].id()==resource,"coleta transfere item único");
        check(!m.act(0,"pick").success(),"capacidade unitária");
        m.x[0]=7;m.y[0]=6;
        check(m.act(0,"drop").deliveredId()==resource && m.score[0]==1,"depósito confirma placar");
        check(!m.act(0,"drop").success() && m.score[0]==1,"depósito repetido não pontua");
        m.x[0]=6;m.y[0]=6;
        check(!m.act(0,"east").success(),"entrada no depósito exige carga");
        m.x[0]=0;m.y[0]=0;
        check(!m.act(0,"west").success(),"borda não atravessável");
        m.wall[1][0]=true;
        check(!m.act(0,"east").success(),"obstáculo não atravessável");
        check(m.act(0,"mark:teste").success() && "teste".equals(m.marks[0][0]),"marca de cinco caracteres");
        check(m.perceive(0).stream().anyMatch(c->"teste".equals(c.mark())),"marca incluída na percepção local");
        check(!m.act(0,"mark:longa6").success(),"marca longa rejeitada");
        check(m.act(0,"unmark").success() && m.marks[0][0]==null,"marca removida");
        m.assertConservation();check(true,"conservação de itens e valores");
        ContestModel a=model(),b=model();
        for(int step=0;step<500;step++) {
            if(a.actor()!=b.actor())throw new AssertionError("ordem não reproduzível");
            int id=a.actor();String action=List.of("north","east","south","west","pick","drop","skip").get(step%7);
            if(!a.act(id,action).equals(b.act(id,action)))throw new AssertionError("resultado não reproduzível");
            a.advance();b.advance();
        }
        check(Arrays.equals(a.x,b.x) && Arrays.equals(a.score,b.score),"500 ações reproduzíveis");
        var navigator=new jia.contest_route();var u=new jason.asSemantics.Unifier();
        navigator.execute(null,u,new jason.asSyntax.Term[]{jason.asSyntax.ASSyntax.parseTerm("p(0,0,1,0,0,15,13,7,5,1,[d(7,6)],[c(7,5,0,0,0,0,0),c(7,6,0,0,0,1,0)],[])"),jason.asSyntax.ASSyntax.createAtom("update"),new jason.asSyntax.VarTerm("State")});
        navigator.execute(null,u,new jason.asSyntax.Term[]{jason.asSyntax.ASSyntax.createAtom("none"),jason.asSyntax.ASSyntax.createAtom("home"),new jason.asSyntax.VarTerm("Move")});
        check(!u.get("Move").toString().equals("\"skip\""),"minério em trânsito cede passagem no depósito ocupado");
        try(TeamInstitution institution=new TeamInstitution(0)) {
            check(institution.group.isWellFormed(),"grupo Moise formado com papéis e cardinalidades");
            institution.accept(1,0);check(institution.state(1).equals("active"),"NPL ativa obrigação de entrega");
            institution.delivered(1,0);check(institution.state(1).equals("fulfilled"),"NPL cumprida e meta Moise satisfeita");
            institution.accept(2,1);institution.expire(2);check(institution.state(2).equals("unfulfilled"),"prazo vencido sem entrega");
            institution.cancel(2);check(institution.state(2).equals("unfulfilled"),"liberação preserva violação anterior");
            institution.delivered(2,1);check(institution.state(2).equals("unfulfilled"),"entrega tardia não apaga violação");
            institution.accept(3,2);institution.cancel(3);check(institution.state(3).equals("inactive"),"alvo cancelado inativa sem violação");
            boolean denied=false;try {institution.accept(4,7);} catch(IllegalStateException e){denied=true;}
            check(denied,"agente de outra equipe não assume missão");
            check(institution.counts().get("unknown")==0,"todos os estados normativos identificados");
        }
        System.out.println("CONTEST_CHECKS|PASS|checks="+checks);
        System.exit(0);
    }
}
