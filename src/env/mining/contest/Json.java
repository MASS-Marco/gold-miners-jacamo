package mining.contest;
import java.util.*;
/** Serialização dos registros de pesquisa, sem dependência adicional. */
public final class Json {
    private Json() { }
    public static String of(Object o) {
        if(o==null) return "null";
        if(o instanceof Number || o instanceof Boolean) return o.toString();
        if(o instanceof Map<?,?> m) {
            StringJoiner j=new StringJoiner(",","{","}");
            m.forEach((k,v)->j.add(of(k.toString())+":"+of(v))); return j.toString();
        }
        if(o instanceof Collection<?> c) { StringJoiner j=new StringJoiner(",","[","]"); for(Object v:c)j.add(of(v)); return j.toString(); }
        return "\""+o.toString().replace("\\","\\\\").replace("\"","\\\"").replace("\n","\\n").replace("\r","\\r").replace("\t","\\t")+"\"";
    }
}
