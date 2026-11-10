// As prioridades ficam nos planos BDI; a ação interna calcula caminhos sobre conhecimento recebido.
{ include("$jacamoJar/templates/common-cartago.asl") }
!cycle.

+!cycle <- sense(Text); .term2string(Packet,Text); !receive(Packet).
+!receive(done) <- finish(Last); !finish(Last).
+!receive(Packet) : Packet \== done
 <- jia.contest_route(Packet,update,State);
    -+state(State);
    !work(State);
    !!cycle.

// Carga já assumida tem prioridade sobre novas oportunidades.
+!work(state(Game,Round,Carry,OnDepot)) : Carry > 0 & OnDepot == true
 <- act("drop").
+!work(state(Game,Round,Carry,OnDepot)) : Carry > 0 & OnDepot == false
 <- jia.contest_route(none,home,Move); act(Move).
// O depósito é compartilhado: após entregar, libera-se a célula.
+!work(state(Game,Round,0,true))
 <- jia.contest_route(none,leave,Move); act(Move).
+!work(state(Game,Round,0,false))
 <- jia.contest_route(none,target,choice(Ore,Move));
    reserve(Ore,Accepted);
    !execute(Accepted,Move).
+!execute(true,Move) <- act(Move).
+!execute(false,Move) <- act("skip").
+!finish(true) <- .stopMAS.
+!finish(false).
-!cycle <- .print("CONTEST|FAIL|cycle"); .stopMAS.
-!receive(Packet) <- .print("CONTEST|FAIL|receive ",Packet); .stopMAS.
