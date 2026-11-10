{ include("$jacamoJar/templates/common-cartago.asl") }
ready.

+discovery(Game,Ore,X,Y,Seen,Correlation)[source(ponte)]
 <- .term2string(Game,GameText); .term2string(Ore,OreText); .term2string(Correlation,CorrelationText);
    envelope(GameText,OreText,X,Y,Seen,CorrelationText,Accepted);
    !accept(Accepted,X,Y,Correlation);
    +checked(Game,Seen,Correlation,Accepted).
+!accept(true,X,Y,Correlation) <- +target(X,Y); +receipt(Correlation).
+!accept(false,X,Y,Correlation).

+begin_case[source(ponte)] : not started <- +started; !run; closeCase; .stopMAS.
+!run : target(X,Y) <- decision(X,Y); !walk(X,Y); collect; !walk(1,1); deposit.
+!run : not target(_,_) <- !wait_steps(10).
+!wait_steps(0).
+!wait_steps(N) : N > 0 <- waitTick; !wait_steps(N-1).
+!walk(X,Y) <- position(PX,PY); !advance(PX,PY,X,Y).
+!advance(X,Y,X,Y).
+!advance(PX,PY,X,Y) : PX < X <- move("east"); !walk(X,Y).
+!advance(PX,PY,X,Y) : PX > X <- move("west"); !walk(X,Y).
+!advance(X,PY,X,Y) : PY < Y <- move("south"); !walk(X,Y).
+!advance(X,PY,X,Y) : PY > Y <- move("north"); !walk(X,Y).
-!run <- .print("BRIDGE|FAIL|execution"); .stopMAS.
