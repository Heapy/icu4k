import com.ibm.icu.charset.*;
import java.nio.*;
import java.nio.charset.*;
import java.lang.reflect.*;
import java.util.*;
public class MBCSEncoderGoldens {
 static final Class<?> BASE=CharsetEncoderICU.class;
 static final String[] INTS={"errorBufferLength","fromUnicodeStatus","fromUChar32","preFromUFirstCP","preFromUBegin","preFromULength","invalidUCharLength"};
 static Method encode,nio,flush; static final Map<String,Charset> CACHE=new HashMap<>(); static boolean fallback;
 static Field f(String n)throws Exception{var f=BASE.getDeclaredField(n);f.setAccessible(true);return f;}
 static void set(Object o,String n,int v)throws Exception{f(n).setInt(o,v);}
 static char[] chars(Object o,String n)throws Exception{return (char[])f(n).get(o);}
 static byte[] bytes(Object o,String n)throws Exception{return (byte[])f(n).get(o);}
 static final Object NON_STRING=new Object(){public int hashCode(){return 17;}public boolean equals(Object o){return o instanceof String&&o.equals("D");}};
 static CharsetEncoderICU make(String name,int mode,int seed)throws Exception{
  Charset cs=CACHE.get(name);if(cs==null||mode==8||mode==9){var clazz=Class.forName("com.ibm.icu.charset.CharsetMBCS");var ctor=clazz.getDeclaredConstructor(String.class,String.class,String[].class);ctor.setAccessible(true);cs=(Charset)ctor.newInstance(name,"x-icu4k-test",new String[0]);if(mode!=8&&mode!=9)CACHE.put(name,cs);}var e=(CharsetEncoderICU)cs.newEncoder();e.setFallbackUsed(fallback);
  if(mode==1||mode==8||mode==9){e.onMalformedInput(CodingErrorAction.REPLACE);e.onUnmappableCharacter(CodingErrorAction.REPLACE);if(mode==8)e.replaceWith(new byte[]{42});if(mode==9)e.replaceWith(new byte[]{26});}
  else if(mode==2){e.onMalformedInput(CodingErrorAction.IGNORE);e.onUnmappableCharacter(CodingErrorAction.IGNORE);}
  else if(mode>=3){Object context=mode==4?"D":mode==5?"X":mode==6?"C":mode==7?"J":mode==10||mode==16?"i":mode==11||mode==12?"replay":mode==13?"U":mode==14?"S":mode==15||mode==17||mode==18?NON_STRING:mode==19?"other":null;
   CharsetCallback.Encoder cb=mode==10||mode==18?CharsetCallback.FROM_U_CALLBACK_SKIP:mode>=16?CharsetCallback.FROM_U_CALLBACK_SUBSTITUTE:CharsetCallback.FROM_U_CALLBACK_ESCAPE;
   if(mode==11||mode==12){int[] count={0};cb=(encoder,ctx,source,target,offsets,buffer,length,cp,error)->{try{if(count[0]++==0){chars(encoder,"preFromUArray")[0]='R';set(encoder,"preFromULength",-1);return mode==11?CoderResult.UNDERFLOW:CoderResult.OVERFLOW;}return error;}catch(Exception ex){throw new RuntimeException(ex);}};}
   final CharsetCallback.Encoder original=cb;int[] depth={0};cb=(encoder,ctx,source,target,offsets,buffer,length,cp,error)->{if(depth[0]>=8)return error;depth[0]++;try{return original.call(encoder,ctx,source,target,offsets,buffer,length,cp,error);}finally{depth[0]--;}};
   e.setFromUCallback(CoderResult.malformedForLength(1),cb,context);e.setFromUCallback(CoderResult.unmappableForLength(1),cb,context);
  }
  if(seed==1||seed==2){chars(e,"preFromUArray")[0]=(char)(seed==1?'A':0xd800);chars(e,"preFromUArray")[1]=(char)(seed==1?'B':0xdc00);set(e,"preFromULength",-2);}
  else if(seed==3){bytes(e,"errorBuffer")[0]=1;bytes(e,"errorBuffer")[1]=2;bytes(e,"errorBuffer")[2]=(byte)0xff;set(e,"errorBufferLength",3);}
  else if(seed==4)set(e,"fromUChar32",0xd800);
  else if(seed==5){set(e,"preFromUFirstCP",0x10000);set(e,"preFromULength",1);chars(e,"preFromUArray")[0]='X';}
  return e;
 }
 static String run(String name,String hex,int split,int capacity,int mode,int seed,int backend,boolean nioMode,boolean local)throws Exception{
  char[] raw=new char[hex.length()/4];for(int i=0;i<raw.length;i++)raw[i]=(char)Integer.parseInt(hex.substring(i*4,i*4+4),16);
  char[] padded=new char[raw.length+4];System.arraycopy(raw,0,padded,2,raw.length);
  CharBuffer source=backend==1||backend==2||backend==7?CharBuffer.wrap(padded,2,raw.length).slice():CharBuffer.wrap(raw);
  if(backend==2||backend==3||backend==5)source=source.asReadOnlyBuffer();if(backend==7){source=ByteBuffer.allocateDirect(raw.length*2).asCharBuffer();source.put(raw).flip();}
  var e=make(name,mode,seed);int h=1,count=0;boolean flushing=false;int end=Math.min(split,raw.length);source.limit(end);
  if(local)source=CharBuffer.wrap(padded,2,end).slice();
  for(;;){int cap=count%5==0?0:capacity;byte[] output=new byte[cap+4];ByteBuffer target=backend==1||backend==2||backend==7?ByteBuffer.wrap(output,2,cap).slice():backend==5||backend==6?ByteBuffer.allocateDirect(cap):ByteBuffer.allocate(cap);if(backend==4)target=target.asReadOnlyBuffer();var offsets=IntBuffer.allocate(cap);
   CoderResult result=null;String text;boolean failed=false;
   try{result=(CoderResult)(nioMode?(flushing?flush.invoke(e,target):nio.invoke(e,source,target)):encode.invoke(e,source,target,offsets,end==raw.length));text=result.toString();}
   catch(InvocationTargetException ex){Throwable t=ex.getCause();if(t instanceof BufferOverflowException)text="THROW:overflow";else if(t instanceof IllegalArgumentException)text="THROW:argument";else if(t instanceof IndexOutOfBoundsException)text="THROW:bounds";else if(t instanceof ClassCastException)text="THROW:cast";else if(t instanceof ReadOnlyBufferException)text="THROW:readonly";else if(t instanceof IllegalStateException)text="THROW:state";else throw ex;failed=true;}
   h=31*h+text.hashCode();h=31*h+source.position();h=31*h+target.position();h=31*h+offsets.position();for(int i=0;i<target.position();i++)h=31*h+target.get(i);for(int i=0;i<offsets.position();i++)h=31*h+offsets.get(i);
   for(String n:INTS)h=31*h+f(n).getInt(e);for(String n:new String[]{"useSubChar1","useFallback"})h=31*h+(f(n).getBoolean(e)?1:0);
   h=31*h+Arrays.hashCode(bytes(e,"errorBuffer"));h=31*h+Arrays.hashCode(chars(e,"preFromUArray"));h=31*h+Arrays.hashCode(chars(e,"invalidUCharBuffer"));Object ctx=f("fromUContext").get(e);h=31*h+(ctx==null?0:ctx.hashCode());h=31*h+Arrays.hashCode(e.replacement());h=31*h+e.malformedInputAction().toString().hashCode();h=31*h+e.unmappableCharacterAction().toString().hashCode();
   var cs=e.charset();for(String n:new String[]{"subChar1","subCharLen"}){Field pf=null;for(Class<?> c=cs.getClass();c!=null;c=c.getSuperclass())try{pf=c.getDeclaredField(n);break;}catch(NoSuchFieldException ignore){}pf.setAccessible(true);h=31*h+((Number)pf.get(cs)).intValue();}h=31*h+Arrays.hashCode((byte[])get(cs,"subChar"));h=31*h+Arrays.hashCode((byte[])get(get(get(cs,"sharedData"),"staticData"),"subChar"));
   if(++count>=64)break;if(failed)break;
   if(nioMode){if(result.isUnderflow()){if(flushing)break;if(end==raw.length)flushing=true;else{end=Math.min(end+split,raw.length);source.limit(end);}}continue;}
   if(result.isUnderflow()&&source.position()==source.limit()){if(end==raw.length)break;int start=end;end=Math.min(end+split,raw.length);if(local)source=CharBuffer.wrap(padded,2+start,end-start).slice();else source.limit(end);}
  }
  return name+"|"+hex+"|"+split+"|"+capacity+"|"+mode+"|"+seed+"|"+backend+"|"+nioMode+"|"+local+"|"+count+"|"+h;
 }
 public static void main(String[]args)throws Exception{
  encode=BASE.getDeclaredMethod("encode",CharBuffer.class,ByteBuffer.class,IntBuffer.class,boolean.class);encode.setAccessible(true);nio=BASE.getDeclaredMethod("encodeLoop",CharBuffer.class,ByteBuffer.class);nio.setAccessible(true);flush=BASE.getDeclaredMethod("implFlush",ByteBuffer.class);flush.setAccessible(true);
  System.out.println("// Generated independently from ICU4J 78.3 by scripts/oracles/MBCSEncoderGoldens.java.\npackage io.github.heapy.icu4k.charset\n\ninternal val mbcsEncoderGoldenRows = listOf(");
  try(var paths=java.nio.file.Files.list(java.nio.file.Path.of(args[0]))){for(var p:paths.filter(p->p.toString().endsWith(".cnv")).sorted().toList())for(String suffix:new String[]{"",",swaplfnl"}){String name=p.getFileName().toString().replace(".cnv","")+suffix;for(int group=0;group<9;group++)System.out.println("    \""+name+"|"+group+"|"+group(name,group)+"\",");}}
  System.out.println(");");
 }
 static Object get(Object o,String name)throws Exception{for(Class<?> c=o.getClass();c!=null;c=c.getSuperclass())try{var f=c.getDeclaredField(name);f.setAccessible(true);return f.get(o);}catch(NoSuchFieldException ignore){}throw new NoSuchFieldException(name);}
 static final String[] CASES={"","0000","00410042","00a500e90100","001b000a0085","4e005b57","e000f8ff","d800","dc00","d800dc00","d8000041","d83dde00","dbffdfff","ffff"};
 static String group(String name,int group)throws Exception{
  int hash=1,count=0;
  if(group==8){for(boolean flag:new boolean[]{false,true}){fallback=flag;var e=make(name,0,0);var query=e.getClass().getDeclaredMethod("fromUChar32",int.class,int[].class,boolean.class);query.setAccessible(true);for(int cp=0;cp<65536;cp++){int[] value={123};hash=31*hash+(Integer)query.invoke(e,cp,value,flag);hash=31*hash+value[0];count++;}for(int cp:new int[]{0x10000,0x1f600,0xe0000,0xf0000,0xffffd,0x100000,0x10fffd,0x10ffff}){int[] value={123};hash=31*hash+(Integer)query.invoke(e,cp,value,flag);hash=31*hash+value[0];count++;}}return count+"|"+hash;}
  for(boolean flag:new boolean[]{false,true}){fallback=flag;
   if(group==0){for(String hex:CASES)for(int split:new int[]{1,3})for(int cap:new int[]{1,3})for(int mode:new int[]{0,1,2,4}){hash=31*hash+run(name,hex,split,cap,mode,0,0,false,false).hashCode();count++;}}
   else if(group==1||group==2){for(String hex:new String[]{"","0041d800dc00","4e005b57","d8000041"})for(int split:new int[]{1,3})for(int cap:new int[]{1,3})for(int mode:new int[]{0,1,4}){hash=31*hash+run(name,hex,split,cap,mode,0,0,group==1,group==2).hashCode();count++;}}
   else if(group==3){for(String hex:new String[]{"","0041d800dc00","0100"})for(int seed=1;seed<=5;seed++)for(int cap:new int[]{1,3})for(int mode:new int[]{0,1,4}){hash=31*hash+run(name,hex,1,cap,mode,seed,0,false,false).hashCode();count++;}}
   else if(group==4){for(String hex:new String[]{"0041dfff0042","4e000100"})for(int backend:new int[]{2,4,5,7})for(int mode:new int[]{8,9,6,12,13,14,15,17}){hash=31*hash+run(name,hex,1,3,mode,0,backend,false,false).hashCode();count++;}}
   else if(group==5){for(String hex:extensions(name))for(int mode:new int[]{0,1,4}){hash=31*hash+run(name,hex,mode==4?3:1,mode==0?1:3,mode,0,0,false,mode==1).hashCode();count++;}}
   else if(group==6){var all=new StringBuilder(262144);for(int c=0;c<65536;c++)all.append(String.format("%04x",c));for(int mode:new int[]{1,2}){hash=31*hash+run(name,all.toString(),65536,524288,mode,0,0,false,false).hashCode();count++;}}
   else if(group==7){make(name,0,0);var cs=CACHE.get(name);var data=get(get(cs,"sharedData"),"mbcs");if(((Number)get(data,"outputType")).intValue()==12){var options=cs.getClass().getSuperclass().getDeclaredField("options");options.setAccessible(true);int original=options.getInt(cs);for(int bits:new int[]{0x1000,0x2000,0x4000,0x7000}){options.setInt(cs,original|bits);for(String hex:new String[]{"00414e005b570042","4e005b57","d800dc00"})for(int cap:new int[]{1,2,3}){hash=31*hash+run(name,hex,3,cap,1,0,0,false,false).hashCode();count++;}}options.setInt(cs,original);}if(name.contains("gb18030")){for(int cp:GB)for(int delta=-1;delta<=1;delta++){int c=cp+delta;if(c<0||c>0x10ffff)continue;String hex=hexCP(c);for(int split:new int[]{1,3})for(int cap:new int[]{1,2,3}){hash=31*hash+run(name,hex,split,cap,1,0,0,false,false).hashCode();count++;}}}}
  }return count+"|"+hash;
 }
 static String hexCP(int cp){return cp<=0xffff?String.format("%04x",cp):String.format("%04x%04x",(cp>>>10)+0xd7c0,(cp&1023)+0xdc00);}
 static Buffer view(ByteBuffer b,int index,boolean ints){var v=b.duplicate().order(b.order()).position(b.getInt(index*4));return ints?v.asIntBuffer():v.asCharBuffer();}
 static void record(Set<String> tails,String prefix){tails.add(prefix);tails.add(prefix+"5555");}
 static void walk(CharBuffer chars,IntBuffer values,int index,String prefix,Set<String> tails){record(tails,prefix);for(int i=1;i<=chars.get(index);i++){int v=values.get(index+i);if(v==0)continue;String next=prefix+String.format("%04x",(int)chars.get(index+i));if((v>>>24)==0)walk(chars,values,v,next,tails);else record(tails,next);}}
 static List<String> extensions(String name)throws Exception{
  make(name,0,0);var b=(ByteBuffer)get(get(get(CACHE.get(name),"sharedData"),"mbcs"),"extIndexes");var inputs=new ArrayList<String>();if(b==null||b.getInt(44)<=0)return inputs;
  var s12=(CharBuffer)view(b,10,false);var s3=(CharBuffer)view(b,13,false);var s3b=(IntBuffer)view(b,15,true);var chars=(CharBuffer)view(b,5,false);var values=(IntBuffer)view(b,6,true);
  for(int cp=0;cp<Math.min(b.getInt(44)*1024,0x110000);cp++){int index=s3.get((s12.get(s12.get(cp>>>10)+((cp>>>4)&63))<<2)+(cp&15)),value=s3b.get(index);if(value==0)continue;var tails=new TreeSet<String>();if(value>=0&&value<0x1f0000)walk(chars,values,value,"",tails);else record(tails,"");for(String tail:tails)inputs.add(hexCP(cp)+tail);}
  return inputs;
 }
 static final int[] GB={0x10000,0x10ffff,0x9fa6,0xd7ff,0x452,0x1e3e,0x1e40,0x200f,0xe865,0xf92b,0x2643,0x2e80,0xfa2a,0xfe2f,0x3ce1,0x4055,0x361b,0x3917,0x49b8,0x4c76,0x4160,0x4336,0x478e,0x4946,0x44d7,0x464b,0xffe6,0xffff};

}
