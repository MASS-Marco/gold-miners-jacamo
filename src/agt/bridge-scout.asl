{ include("$jacamoJar/templates/common-cartago.asl") }
!observe.
+!observe <- discover(Text); .term2string(Discovery,Text); +Discovery; +ready.
