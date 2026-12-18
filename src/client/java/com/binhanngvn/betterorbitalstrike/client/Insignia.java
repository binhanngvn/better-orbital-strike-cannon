package com.binhanngvn.betterorbitalstrike.client;

import net.minecraft.resources.Identifier;

public enum Insignia {
    STRIKE("Strike",0xff65eaff), FUSION("Fusion",0xffffad55), TIME("Time",0xffffdf8c),
    ECLIPSE("Eclipse",0xffc694ff), DRAGON("Dragon",0xffff809e);

    public final int color;
    public final Identifier toast,locked,earned;
    private final String caption;
    Insignia(String name,int color){
        caption=name;
        this.color=color;
        toast=sprite("toast"+ordinal());
        locked=sprite("badge"+ordinal()+"_0");
        earned=sprite("badge"+ordinal()+"_1");
    }
    private static Identifier sprite(String name){
        return Identifier.fromNamespaceAndPath("betterorbitalstrike","atlas/"+name);
    }
    public static Insignia forId(String id){
        if(id.startsWith("first_"))return STRIKE;
        if(id.startsWith("time_"))return TIME;
        if(id.startsWith("tnt_"))return FUSION;
        return id.equals("kill_ender_dragon")?DRAGON:ECLIPSE;
    }
    public String label(String id){
        return caption+"  /  "+switch(id){
            case "first_stab_shot","tnt_x9","time_shard","nuke_clear" -> "I";
            case "first_nuke_shot","tnt_x18","time_gear","fracture" -> "II";
            case "first_lawnuke_shot","time_clock" -> "III";
            case "time_stop" -> "IV";
            case "constellation" -> "Nova";
            case "panic" -> "Rift";
            default -> "End";
        };
    }
    public static float reveal(long ms,int start,int duration){
        float t=Math.clamp((ms-start)/(float)duration,0f,1f);
        return t*t*(3-2*t);
    }
    public void unlock(Pixel pen,long ms,int edge){
        float flash=reveal(ms,0,175)-reveal(ms,175,350);
        if(flash>0){
            int white=((int)(flash*205)<<24)|0xfff3c9;
            for(int i=0;i<8;i++){
                double a=i*Math.PI/4+flash*.21,r=10+5*reveal(ms,0,525);
                int x=16+(int)Math.round(r*Math.cos(a)),y=16+(int)Math.round(r*Math.sin(a));
                pen.draw(x-1,y-1,x+1,y+1,white);
            }
        }
        if(ms<760){
            int tail=Math.max(30,edge-25);
            pen.draw(tail,1,edge,2,color);
            pen.draw(tail,30,edge,31,color);
            pen.draw(edge-3,1,edge,2,0xfffff8db);
            pen.draw(edge-3,30,edge,31,0xfffff8db);
        }
    }
    @FunctionalInterface public interface Pixel {void draw(int x,int y,int x2,int y2,int color);}
    public void animate(Pixel pen,long ms){
        double t=ms*.002;
        for(int i=0;i<9;i++){
            double a=t+i*Math.PI*2/9;
            double u=(ms*.00064+i*.23)%1;
            int x=16,y=16;
            switch(this){
                case STRIKE -> {x=137+(int)(u*20);y=12-i%3-(int)(u*8);}
                case FUSION -> {x+=(int)(Math.cos(a)*(10+5*u));y+=(int)(Math.sin(a)*(10+5*u));}
                case TIME -> {x=138+(int)(Math.sin(t)*i);y=8-(int)(Math.cos(t)*i*.7);}
                case ECLIPSE -> {x+=(int)(14*Math.cos(a));y+=(int)(7*Math.sin(a)-5*Math.cos(a));}
                case DRAGON -> {x=133+i*2;y=10-(int)(Math.abs(Math.sin(a))*7);}
            }
            pen.draw(x,y,x+1,y+1,i==0?0xffffffff:color);
        }
    }
}
