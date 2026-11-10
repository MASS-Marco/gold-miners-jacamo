package jia;

import jason.asSemantics.*;
import jason.asSyntax.*;
import java.util.*;
import mining.contest.ContestModel;

/** Memória privada e busca em largura. Não contém referência ao artefato ou mapa real. */
public class contest_route extends DefaultInternalAction {
    private int game=-1,round,id,strategy,w,h,x,y,carry;
    private long seed;
    private int[][] ore,value,stamp,visits,occupant;
    private boolean[][] known,wall;
    private final List<int[]> depots=new ArrayList<>();
    private final Map<Integer,Integer> owners=new HashMap<>();
    private int preferred;
    private int number(Term t) throws Exception { return (int)((NumberTerm)t).solve(); }
    @Override public Object execute(TransitionSystem ts,Unifier un,Term[] args) throws Exception {
        String mode=args[1].toString();
        Term result;
        if(mode.equals("update")) {
            update((Structure)args[0]);
            result=ASSyntax.parseTerm("state("+game+","+round+","+carry+","+isDepot(x,y)+")");
        } else if(mode.equals("home")) {
            int[] distances=search(); int best=-1;
            for(int[] d:depots) { int cell=d[0]*h+d[1]; if(distances[cell]>=0 && (best<0 || distances[cell]<distances[best])) best=cell; }
            // Se o acesso está ocupado, cede espaço para que o colega consiga sair.
            result=ASSyntax.createString(best<0?explore(true):moveTo(best));
        } else if(mode.equals("leave")) result=ASSyntax.createString(explore(true));
        else if(mode.equals("target")) {
            int[] distances=search(); int target=-1; double score=Double.POSITIVE_INFINITY;
            for(int xx=0;xx<w;xx++) for(int yy=0;yy<h;yy++) if(ore[xx][yy]>0 && !reservedByOther(ore[xx][yy])) {
                int cell=xx*h+yy; if(distances[cell]<0) continue;
                int back=depots.stream().mapToInt(d->Math.abs(d[0]-cell/h)+Math.abs(d[1]-cell%h)).min().orElse(0);
                double cost=(distances[cell]+back+2.0)/value[xx][yy];
                // Mantém a intenção enquanto o alvo continua viável.
                if(ore[xx][yy]==preferred || Objects.equals(owners.get(ore[xx][yy]),id)) cost-=1000;
                cost+=tie(xx,yy)*0.00001;
                if(cost<score) { score=cost;target=cell; }
            }
            int selected=0;String move;
            if(target>=0) { selected=ore[target/h][target%h]; preferred=selected; move=target==x*h+y?"pick":moveTo(target); }
            else { preferred=0;move=explore(false); }
            result=ASSyntax.createStructure("choice",ASSyntax.createNumber(selected),ASSyntax.createString(move));
        } else throw new IllegalArgumentException("Modo de navegação desconhecido");
        return un.unifies(args[2],result);
    }
    private void update(Structure p) throws Exception {
        int newGame=number(p.getTerm(0)); round=number(p.getTerm(1)); seed=(long)((NumberTerm)p.getTerm(2)).solve();
        id=number(p.getTerm(3));strategy=number(p.getTerm(4));w=number(p.getTerm(5));h=number(p.getTerm(6));
        x=number(p.getTerm(7));y=number(p.getTerm(8));carry=number(p.getTerm(9));
        if(newGame!=game) {
            game=newGame;ore=new int[w][h];value=new int[w][h];stamp=new int[w][h];visits=new int[w][h];occupant=new int[w][h];known=new boolean[w][h];wall=new boolean[w][h];preferred=0;
            for(int[] col:stamp) Arrays.fill(col,-1);
            for(int[] col:occupant) Arrays.fill(col,-1);
        }
        visits[x][y]++;depots.clear();owners.clear();
        for(Term term:(ListTerm)p.getTerm(10)) { Structure d=(Structure)term;depots.add(new int[]{number(d.getTerm(0)),number(d.getTerm(1))}); }
        for(Term term:(ListTerm)p.getTerm(11)) {
            Structure c=(Structure)term;int xx=number(c.getTerm(0)),yy=number(c.getTerm(1)),time=number(c.getTerm(6));
            if(time<stamp[xx][yy]) continue;
            stamp[xx][yy]=time;known[xx][yy]=true;wall[xx][yy]=number(c.getTerm(2))==1;
            ore[xx][yy]=number(c.getTerm(3));value[xx][yy]=number(c.getTerm(4));occupant[xx][yy]=number(c.getTerm(5));
        }
        for(Term term:(ListTerm)p.getTerm(12)) {Structure r=(Structure)term;owners.put(number(r.getTerm(0)),number(r.getTerm(1)));}
        for(int xx=0;xx<w;xx++) for(int yy=0;yy<h;yy++) if(carry>0 && ore[xx][yy]==carry) ore[xx][yy]=0;
    }
    private boolean reservedByOther(int resource) { return strategy>0 && owners.containsKey(resource) && owners.get(resource)!=id; }
    private boolean isDepot(int xx,int yy) { return depots.stream().anyMatch(d->d[0]==xx && d[1]==yy); }
    private double tie(int xx,int yy) { return (ContestModel.mix(seed,100000L+id*2000L+xx*31L+yy)>>>11)*0x1.0p-53; }
    private int[] previous;
    private int[] search() {
        int[] dist=new int[w*h];Arrays.fill(dist,-1);previous=new int[w*h];Arrays.fill(previous,-1);
        ArrayDeque<Integer> q=new ArrayDeque<>();int start=x*h+y;dist[start]=0;q.add(start);
        int[][] dirs={{0,-1},{1,0},{0,1},{-1,0}};
        int rotation=(int)Math.floorMod(ContestModel.mix(seed,round*8L+id),4);
        while(!q.isEmpty()) {
            int cell=q.remove();int xx=cell/h,yy=cell%h;
            for(int k=0;k<4;k++) {
                int[] d=dirs[(k+rotation)%4];int nx=xx+d[0],ny=yy+d[1];
                if(nx<0||ny<0||nx>=w||ny>=h||wall[nx][ny]) continue;
                if(carry==0 && isDepot(nx,ny)) continue;
                // Só se evita ocupação recente, que pode ter mudado desde a observação.
                if((nx!=x || ny!=y) && occupant[nx][ny]>=0 && stamp[nx][ny]>=round*8-4) continue;
                int next=nx*h+ny;
                if(dist[next]<0) {dist[next]=dist[cell]+1;previous[next]=cell;q.add(next);}
            }
        }
        return dist;
    }
    private String moveTo(int target) {
        int start=x*h+y;
        if(target==start) return "skip";
        if(previous[target]<0) return "skip";
        int next=target;
        while(previous[next]!=start) { next=previous[next];if(next<0)return "skip"; }
        if(next/h>x)return "east";if(next/h<x)return "west";if(next%h>y)return "south";return "north";
    }
    private String explore(boolean leaving) {
        int[] dist=search();int best=-1;double score=Double.POSITIVE_INFINITY;
        for(int xx=0;xx<w;xx++) for(int yy=0;yy<h;yy++) {
            int cell=xx*h+yy;if(dist[cell]<=0 || isDepot(xx,yy))continue;
            if(leaving && dist[cell]!=1)continue;
            int novelty=0;
            for(int dx=-1;dx<=1;dx++) for(int dy=-1;dy<=1;dy++) {
                int nx=xx+dx,ny=yy+dy;if(nx>=0&&ny>=0&&nx<w&&ny<h&&!known[nx][ny])novelty++;
            }
            double cost=dist[cell]+visits[xx][yy]*2.0-novelty*2.2+tie(xx,yy);
            if(cost<score) {score=cost;best=cell;}
        }
        return best<0?"skip":moveTo(best);
    }
}
