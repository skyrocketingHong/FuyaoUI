package ing.fuyaoskyrocket.ui.component.delete

import android.graphics.*
import android.annotation.TargetApi
import androidx.compose.ui.geometry.Offset
import kotlin.math.*
import kotlin.random.Random

@TargetApi(33)
internal class Fire(bitmap: Bitmap, hit: Offset, private val k: Float, private val plume: Boolean,
    theme: Boolean, accent: Int, dark: Boolean) {
    private val w = bitmap.width.toFloat()
    private val h = bitmap.height.toFloat()
    private val shader = RuntimeShader(Common + if (plume) Plume else Burn)
    private val fill = Paint()
    private val spark = Paint(Paint.ANTI_ALIAS_FLAG)
    private val color = if (theme) accent else if (plume) 0xffffedbd.toInt() else 0xffff9e29.toInt()
    private val far = hypot(max(hit.x,w-hit.x),max(hit.y,h-hit.y)*1.15f)
    private val points = List(if (plume) 50 else 64) { i ->
        val x = if (plume) w/2 + (Random.nextFloat()-.5f)*min(w,160*k) else Random.nextFloat()*w
        val y = if (plume) h else Random.nextFloat()*h
        val flake = if (plume) i < 6 else i%5 == 0
        val birth = if (plume) { if (flake) .25f+.13f*i else .15f+.7f*Random.nextFloat() }
            else min(1.12f,hypot(x-hit.x,(y-hit.y)*1.15f)/far)
        val size = when {
            plume && flake -> 26f
            plume -> 4+8*Random.nextFloat()
            flake -> 3+5*Random.nextFloat()
            else -> 2.5f+2*Random.nextFloat()
        }
        Ember(x,y,birth,if (plume) .55f+.3f*Random.nextFloat() else .5f+.7f*Random.nextFloat(),
            (if (plume) 120+120*Random.nextFloat() else (60+180*Random.nextFloat())*(if (flake) .8f else 1.2f))*k,
            (40*Random.nextFloat()-20)*k,size*k/2,flake)
    }
    private class Ember(val x: Float,val y: Float,val birth: Float,val life: Float,val rise: Float,
        val drift: Float,val r: Float,val flake: Boolean)

    init {
        shader.setInputShader("paper", BitmapShader(bitmap, Shader.TileMode.DECAL, Shader.TileMode.DECAL))
        shader.setFloatUniform("size",w,h)
        shader.setFloatUniform("k", k)
        shader.setFloatUniform("dark", if (dark) 1f else 0f)
        shader.setFloatUniform("ink", Color.red(accent)/255f,Color.green(accent)/255f,Color.blue(accent)/255f,
            if (theme) 1f else 0f)
        if (!plume) {
            shader.setFloatUniform("hit",hit.x,hit.y)
            shader.setFloatUniform("farD",far)
        }
        fill.shader = shader
    }

    fun draw(c: Canvas, t: Float) {
        if (t < 1.25f) {
            shader.setFloatUniform("t", t)
            c.drawRect(-32*k, -(if (plume) 420 else 110)*k,w+32*k,h+28*k,fill)
        }
        for (p in points) {
            val age = t-p.birth
            val a = age/p.life
            if (a !in 0f..1f) continue
            val x = p.x+sin(6*age)*12*k*age+p.drift*a
            val y = p.y-p.rise*a
            val ash = !plume && p.flake
            val r = p.r*(if (plume && p.flake) 1-.77f*a else 1f)
            spark.color = if (ash) Color.LTGRAY else color
            val opacity = min(1f, (1-a)/.55f)*min(1f, ((if (plume) 1.4f else 2f)-t)/.2f)
            spark.alpha = (opacity*(if (ash) 153 else 255)).toInt().coerceIn(0,255)
            c.drawOval(x-r,y-1.4f*r,x+r,y+1.4f*r,spark)
            if (!plume && !ash) {
                spark.color = 0xfffffad6.toInt()
                spark.alpha = (opacity*255).toInt().coerceIn(0,255)
                c.drawCircle(x,y,r*.48f,spark)
            }
        }
    }
}

private const val Common = """
uniform shader paper;
uniform float2 size;
uniform float t, k, dark;
uniform float4 ink;
float hash21(float2 p) {
    float3 a = fract(p.xyx * .1031);
    a += dot(a,a.yzx+33.33);
    return fract((a.x+a.y)*a.z);
}
float noise2(float2 p) {
    float2 a=floor(p), f=fract(p);
    f=f*f*(3.0-2.0*f);
    return mix(mix(hash21(a),hash21(a+float2(1,0)),f.x),
               mix(hash21(a+float2(0,1)),hash21(a+1.0),f.x),f.y);
}
float3 hue(float3 c) { return mix(c, ink.rgb, ink.a); }
float4 over(float4 a,float4 b) { return a+b*(1.0-a.a); }
float4 rgba(float3 c, float a) { return float4(c*a,a); }
float sq(float a) { return a*a; }
"""

private const val Burn = """
uniform float2 hit;
uniform float farD;
float fbm(float2 p) {
    float s=0.0, w=.516;
    for(int i=0;i<5;i++) { s+=noise2(p)*w; p=p*2.03+17.1; w*=.5; }
    return s;
}
float coarse(float2 p) {
    return length((p-hit)*float2(1,1.15))/farD + (fbm(p*.018)-.5)*.42;
}
float band(float d,float a,float b) { return exp(-sq(d/(d>0.0?a:b))); }
half4 main(float2 p) {
    float level=t/1.15*1.4-.1;
    float d=coarse(p)+(fbm(p*.085)-.5)*.05-smoothstep(.6,.78,fbm(p*.03+40.0))*.12-level;
    float lift=sq(clamp(1.0-d/.1,0.0,1.0));
    float2 q=p-(p-hit)/max(1.0,length(p-hit))*9.0*k*lift+float2(0,12.0*k*lift*lift);
    float4 src=paper.eval(q);
    float3 c=src.rgb/max(.001,src.a);
    c=mix(c,float3(.82,.76,.68),lift*.2);
    c=mix(c,float3(.97,.76,.4),.55*(1.0-smoothstep(.05,.17,d)));
    c=mix(c,float3(.42,.2,.07),1.0-smoothstep(.008,.06,d));
    float ch=d+(noise2(p*.05)-.5)*.014;
    c=mix(c,mix(float3(.05,.035,.03),float3(.23,.2,.18),dark),1.0-smoothstep(-.006,.012,d));
    c=mix(c,float3(.74,.7,.66),.85*(1.0-step(.0035,abs(ch+.05))));
    float f=.72+.28*noise2(p*.02+1.5*t);
    c=mix(c,hue(float3(1,.44,.05)),band(d,.05,.012)*.92*f);
    c=mix(c,hue(float3(1,.8,.26)),band(d,.024,.006)*.95*f);
    c=mix(c,float3(1,.98,.84),band(d,.008,.008)*f);
    float points=smoothstep(.78,.84,noise2(p*.17))*smoothstep(.02,.04,d)*(1.0-smoothstep(.1,.15,d));
    c=mix(c,hue(float3(1,.72,.25)),points*(.6+.4*sin(18.0*t+noise2(p*.05)*30.0)));
    float dist=length(max(abs(p-size*.5)-size*.5,float2(0)));
    float4 glow=rgba(hue(float3(1,.62,.22)),exp(-abs(d)/.07-dist/(26.0*k))*.3*(1.0-smoothstep(1.1,1.3,level)));
    float4 sheet=rgba(c,src.a*step(-.0535,ch));
    float n1=noise2(p*float2(.045,.02)+float2(.6,6)*t);
    float n2=noise2(p*float2(.11,.05)+float2(5,9.0*t));
    float tall=(16.0+72.0*smoothstep(.32,.8,n1))*k;
    float sum=0.0;
    for(int i=0;i<5;i++) {
        float a=float(i)*.25;
        float2 b=p+float2(0,tall*a);
        sum+=exp(-sq((coarse(b)-level)/.042))*(1.0-smoothstep(0.0,1.0,a))*.5*paper.eval(b).a;
    }
    float flame=min(1.0,sum)*smoothstep(.2,.62,n1*.7+n2*.3);
    float3 ramp=mix(hue(float3(1,.42,.07)),float3(1,.76,.2),smoothstep(.2,.55,flame));
    ramp=mix(ramp,float3(1,.98,.84),smoothstep(.55,.9,flame));
    return half4(over(rgba(ramp,smoothstep(.03,.62,flame)*.95),over(sheet,glow))*(1.0-smoothstep(1.12,1.25,t)));
}
"""

private const val Plume = """
float2 cells(float2 p) {
    float2 v=float2(9);
    for(int i=-1;i<=1;i++) for(int j=-1;j<=1;j++) {
        float2 cell=floor(p)+float2(float(i),float(j));
        float a=hash21(cell)*6.28+3.2*t;
        float d=length(cell+.5+.38*float2(sin(a),cos(a))-p);
        v=float2(min(v.x,d),min(v.y,max(v.x,d)));
    }
    return v;
}
half4 main(float2 p) {
    float mid=size.x*.5;
    float progress=smoothstep(.04,.84,t);
    float line=size.y*(1.0-progress)+k*((noise2(p*.022+t)-.5)*34.0-80.0*sin(progress*3.14159)*(1.0-abs(p.x-mid)/mid));
    float pull=(1.0-smoothstep(0.0,90.0*k,line-p.y))*smoothstep(.0,.2,t);
    float2 q=p+float2((p.x-mid)*.2*pull+sin(t*9.0+p.y*.03)*pull*4.0,20.0*k*pull);
    float4 src=paper.eval(q);
    float4 base=rgba(mix(src.rgb/max(.001,src.a),float3(1,.83,.68),pull*.55),
        src.a*smoothstep(-10.0*k,0.0,line-p.y)*(1.0-smoothstep(.8,.9,t)));
    float gone=smoothstep(.72,1.16,t);
    float rise=(size.y-p.y)/k-150.0*gone*gone;
    float up=max(0.0,rise);
    float height=clamp(size.y*2.25/k,90.0,300.0)*(.9+.1*sin(8.0*t))*(1.0+1.3*gone*gone)*max(.01,smoothstep(0.0,.16,t));
    float sway=(sin(3.6*t+up*.012)*.08+sin(6.1*t+up*.03)*.03)*up*(1.0+1.2*gone);
    float fan=((p.x-mid)/k-sway)/((49.0+13.0*sin(4.0*t))*(1.0-.6*gone)+up*mix(.75,.32,gone));
    float c1=1.0-abs(sin(fan*3.4+2.6*t+sin(1.7*t)));
    float c2=1.0-abs(sin(fan*7.1-4.0*t+1.3));
    float rel=up/height/(.86+.5*c1*c1+.18*c2*c2);
    float2 uv=float2(fan*2.4,pow(up+20.0,.8)*.02-2.6*t);
    float n=noise2(uv*2.0);
    float2 v=cells(uv+.58*float2(n,noise2(uv+8.0)));
    float m=1.0-length(float2(fan,rel))-(v.x-.35)*.3-gone*(1.25-.55*rel)*(.55+.45*n);
    float a=smoothstep(0.0,12.0,rise+14.0-v.x*46.0)*smoothstep(0.0,.16,t)*(1.0-smoothstep(1.05,1.2,t));
    float3 c=hue(mix(float3(.98,.6,.66),float3(1,.66,.34),n));
    c=mix(c,float3(1,.8,.64),.5*(1.0-v.x));
    c=mix(c,float3(1,.94,.62),1.0-smoothstep(.04,.075,v.y-v.x));
    c=mix(c,float3(1,.97,.84),smoothstep(.45,.9,m));
    float4 halo=rgba(hue(float3(1,.72,.56)),a*mix(.3,.2,dark)*exp(-abs(m)*4.0));
    return half4(over(rgba(c,a*smoothstep(0.0,.07,m)),over(halo,base)));
}
"""
