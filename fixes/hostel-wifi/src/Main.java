package local.miet.wifi;
import android.app.*;
import android.content.*;
import android.net.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.net.*;
import java.util.*;
import org.xmlpull.v1.XmlPullParser;
public class Main extends Activity {
 LinearLayout box; TextView status,result; EditText user,pw; Button login,out,check,change;boolean syncing,canRelease; SharedPreferences prefs;
 static final String CHANGE_NETWORK="local.miet.wifi.CHANGE_NETWORK";
 boolean pendingSwitch;
 static final int PERIODIC_ID=405;
 static final long PERIODIC_MS=15*60*1000L;
 static String lastNotice=""; static long lastNoticeAt;
 boolean dark; int ink,muted,accent,accentSoft,glass,glassBorder,glassNav,danger,onAccent;
 android.graphics.drawable.Drawable[] glyphOn=new android.graphics.drawable.Drawable[4],glyphOff=new android.graphics.drawable.Drawable[4];
 void uiRecheck(){if(visible&&!busy&&pw.length()==0)runAction(0);}
 ConnectivityManager.NetworkCallback uiNetwork=new ConnectivityManager.NetworkCallback(){
  public void onAvailable(Network n){
   if(uiLost&&visible&&!busy&&pw.length()==0){uiLost=false;uiHandler.removeCallbacksAndMessages(null);uiHandler.postDelayed(()->uiRecheck(),1200);}
  }
  public void onLost(Network n){
   SharedPreferences sp=getSharedPreferences("account",0);
   if(visible&&allowed(sp)&&sp.getBoolean("wifi",true)){
    uiLost=true;uiHandler.removeCallbacksAndMessages(null);sp.edit().putString("note","Waiting for hostel Wi-Fi.").apply();}
  }
 };
 boolean uiHandlerRegistered,uiLost;
 final Handler uiHandler=new Handler(Looper.getMainLooper());
 protected void onNewIntent(Intent intent){super.onNewIntent(intent);setIntent(intent);}
 final Runnable countdown=new Runnable(){
 public void run(){
 if(!visible||isDestroyed())return;
 long left=prefs.getLong("waitUntil",0)-System.currentTimeMillis();
 if(prefs.getString("note","").startsWith("Login limit")&&left>0&&allowed(prefs)){
 long sec=(left+999)/1000;
 homeNote.setVisibility(View.VISIBLE);
 homeNote.setText(String.format(Locale.US,"Next app retry in %d:%02d • MIET expiry unknown",sec/60,sec%60));
 homeNote.postDelayed(this,1000);
 }else if(prefs.getString("note","").startsWith("Login limit reached. One retry")){
 homeNote.setText("Retry due. Waiting for Android to run it.");
 if(left < -20000 && !submitting.get() && !busy && allowed(prefs) && !prefs.getBoolean("nudged",false)){
 prefs.edit().putBoolean("nudged",true).apply();
 schedule(Main.this,2,0);
 }else if(left>=-20000)homeNote.postDelayed(this,1000);
 }
 }};
 static final String base="http://192.168.176.1:8090/";
 static synchronized void record(Context context,String event){
 SharedPreferences store=context.getSharedPreferences("account",0);
 String time=new java.text.SimpleDateFormat("dd MMM  HH:mm:ss",Locale.ENGLISH).format(new Date());
 long elapsed=SystemClock.elapsedRealtime()/1000;
 String row=time+"   "+event+"  (+"+(elapsed/60)+"m "+(elapsed%60)+"s)";
 String lines=(row+"\n"+store.getString("events","")).trim();
 String[] items=lines.split("\n");
 store.edit().putString("events",String.join("\n",Arrays.copyOf(items,Math.min(96,items.length)))).apply();
 }
 static final String alias="hostelWifiBoot1";
 static java.security.Key key(boolean create)throws Exception{
 java.security.KeyStore ks=java.security.KeyStore.getInstance("AndroidKeyStore");ks.load(null);
 if(ks.containsAlias(alias))return ks.getKey(alias,null);
 if(!create)throw new java.security.KeyStoreException();
 javax.crypto.KeyGenerator g=javax.crypto.KeyGenerator.getInstance("AES","AndroidKeyStore");
 g.init(new android.security.keystore.KeyGenParameterSpec.Builder(alias,3).setBlockModes("GCM").setEncryptionPaddings("NoPadding").build());return g.generateKey();}
 static void save(SharedPreferences sp,String id,String password)throws Exception{
 javax.crypto.Cipher c=javax.crypto.Cipher.getInstance("AES/GCM/NoPadding");c.init(1,key(true));c.updateAAD(id.getBytes("UTF-8"));
 sp.edit().putString("who",id).putString("iv",android.util.Base64.encodeToString(c.getIV(),2)).putString("sealed",android.util.Base64.encodeToString(c.doFinal(password.getBytes("UTF-8")),2)).apply();}
 static String unlock(SharedPreferences sp,String id)throws Exception{
 javax.crypto.Cipher c=javax.crypto.Cipher.getInstance("AES/GCM/NoPadding");c.init(2,key(false),new javax.crypto.spec.GCMParameterSpec(128,android.util.Base64.decode(sp.getString("iv",""),2)));c.updateAAD(id.getBytes("UTF-8"));
 return new String(c.doFinal(android.util.Base64.decode(sp.getString("sealed",""),2)),"UTF-8");}
 static void notifyUser(Context c,String line){
 long now=System.currentTimeMillis();
 if(line.equals(lastNotice)&&now-lastNoticeAt<45000)return;
 lastNotice=line;lastNoticeAt=now;
 NotificationManager m=c.getSystemService(NotificationManager.class);
 m.createNotificationChannel(new NotificationChannel("wifi","Hostel WiFi",2));
 m.notify(1,new Notification.Builder(c,"wifi").setSmallIcon(android.R.drawable.stat_notify_sync).setContentTitle("Hostel WiFi").setContentText(line).setStyle(new Notification.BigTextStyle().bigText(line)).setAutoCancel(true).setContentIntent(PendingIntent.getActivity(c,0,new Intent(c,Main.class),PendingIntent.FLAG_IMMUTABLE)).build());
 }
 static void schedule(Context c,int attempt,long wait){
 PersistableBundle extras=new PersistableBundle();extras.putInt("attempt",attempt);
 android.app.job.JobInfo j=new android.app.job.JobInfo.Builder(401+attempt,new ComponentName(c,Reconnect.class)).setExtras(extras).setMinimumLatency(wait).setOverrideDeadline(wait==0?0:wait+10000).build();
 c.getSystemService(android.app.job.JobScheduler.class).schedule(j);}
 static void schedulePeriodic(Context c){
 SharedPreferences sp=c.getSharedPreferences("account",0);
 android.app.job.JobScheduler js=c.getSystemService(android.app.job.JobScheduler.class);
 if(!allowed(sp)||!sp.getBoolean("wifi",true)){js.cancel(PERIODIC_ID);return;}
 try{js.schedule(new android.app.job.JobInfo.Builder(PERIODIC_ID,new ComponentName(c,Reconnect.class))
  .setPeriodic(PERIODIC_MS).setPersisted(true).setExtras(new PersistableBundle()).build());}
 catch(Exception ignored){}}
 static boolean allowed(SharedPreferences sp){
 return sp.contains("sealed")&&!sp.getBoolean("paused",false)&&sp.getString("who","").equals(sp.getString("id",""))&&!sp.getString("who","").isEmpty();}
 static final java.util.concurrent.atomic.AtomicBoolean submitting=new java.util.concurrent.atomic.AtomicBoolean();
 Button account,resume,manualEntry;
 CheckBox remember;
 void forget(){
 disable(this,prefs);getSystemService(NotificationManager.class).cancel(1);
 prefs.edit().remove("id").remove("ip").remove("lastLogin").remove("active").remove("verified").remove("waitUntil").remove("manual").remove("paused").apply();
 user.setText("");pw.setText("");remember.setChecked(false);refreshAuto();syncGuard(this);}
 void accountDialog(){
 if(busy||submitting.get()){Toast.makeText(this,"Wait for the current check to finish.",0).show();return;}
 String id=prefs.getString("id","");
 if(id.isEmpty()){go(0);return;}
 boolean release=canRelease;
 String explanation=release?"Sign out "+id+" on this tablet, then erase its stored login. Use that roll number on your laptop and enter a different authorized account here.":"Erase the saved login for "+id+" on this tablet. This cannot close a session on another IP.";
 new AlertDialog.Builder(this).setTitle("Switch account").setMessage(explanation)
 .setNegativeButton("Cancel",null).setPositiveButton(release?"Sign out & forget":"Forget on tablet",(d,w)->{
 if(busy||submitting.get())return;go(0);
 if(release)execute(4,id,"");else{forget();runAction(0);}}).show();}
 static void stopJobs(Context c){android.app.job.JobScheduler js=c.getSystemService(android.app.job.JobScheduler.class);for(int k=401;k<=405;k++)js.cancel(k);}
 static void disable(Context c,SharedPreferences sp){
 stopJobs(c);sp.edit().remove("sealed").remove("iv").remove("who").remove("note").remove("paused").remove("waitUntil").apply();
 try{java.security.KeyStore ks=java.security.KeyStore.getInstance("AndroidKeyStore");ks.load(null);ks.deleteEntry(alias);}catch(Exception ignored){}}
 static void guard(Context c,boolean on){
 Intent i=new Intent(c,Shutdown.class);
 try{if(on)c.startForegroundService(i);else c.stopService(i);}
 catch(Exception ex){record(c,"Shutdown listener unavailable");}}
 public static class Shutdown extends Service {
 final Handler handler=new Handler(Looper.getMainLooper());
 Network current;
 boolean disconnected,validated,closing;
 boolean matches(Network n){
 LinkProperties p=getSystemService(ConnectivityManager.class).getLinkProperties(n);
 if(p!=null)for(LinkAddress l:p.getLinkAddresses())if(l.getAddress().getHostAddress().matches("192[.]168[.](17[6-9]|18[0-9]|19[01])[.][0-9]+"))return true;
 return false;}
 boolean pending,wasHostel;
 String lastIp="";
 String address(LinkProperties p){
 if(p!=null)for(LinkAddress l:p.getLinkAddresses()){String h=l.getAddress().getHostAddress();if(h.matches("192[.]168[.](17[6-9]|18[0-9]|19[01])[.][0-9]+"))return h;}
 return "";}
 void queue(long delay){handler.removeCallbacks(restore);handler.postDelayed(restore,delay);}
 final Runnable restore=()->{
 SharedPreferences sp=getSharedPreferences("account",0);
 if(closing||current==null||!matches(current)||!allowed(sp)||!sp.getBoolean("wifi",true))return;
 if(System.currentTimeMillis()<sp.getLong("waitUntil",0)){record(this,"Waiting for login slot");return;}
 if(submitting.get())return;
 record(this,"Recovery check requested");
 sp.edit().putString("note","Wi-Fi is back. Checking internet...").apply();
 schedule(this,0,0);
 };
 final ConnectivityManager.NetworkCallback network=new ConnectivityManager.NetworkCallback(){
 public void onAvailable(Network n){
 boolean changed=disconnected||current!=null&&!n.equals(current);
 if(changed&&wasHostel&&!closing)record(Shutdown.this,"Wi-Fi network changed");
 current=n;validated=false;disconnected=false;pending=changed;lastIp="";wasHostel=false;
 handler.removeCallbacks(restore);
 }
 public void onLinkPropertiesChanged(Network n,LinkProperties p){
 if(!n.equals(current)||closing)return;
 SharedPreferences sp=getSharedPreferences("account",0);
 String ip=address(p);
 if(ip.isEmpty()){if(!lastIp.isEmpty()){pending=true;lastIp="";record(Shutdown.this,"Hostel IP lost");}return;}
 if(ip.equals(lastIp))return;
 boolean changed=!lastIp.isEmpty();
 wasHostel=true;lastIp=ip;
 boolean lost=sp.getBoolean("lost",false);
 if(pending||lost||changed){
 record(Shutdown.this,(changed?"IP changed • ":"Wi-Fi restored • ")+ip);
 sp.edit().putBoolean("lost",false).apply();pending=false;queue(3200);
 }else if(allowed(sp)&&sp.getBoolean("wifi",true)&&!sp.getBoolean("manual",false)&&!sp.getString("note","").startsWith("Login limit")){
 NetworkCapabilities cap=getSystemService(ConnectivityManager.class).getNetworkCapabilities(n);
 if(cap!=null&&!cap.hasCapability(16)&&SystemClock.elapsedRealtime()>120000)queue(8000);
 }
 }
 public void onLost(Network n){
 if(!n.equals(current))return;
 current=null;validated=false;disconnected=true;handler.removeCallbacks(restore);
 SharedPreferences sp=getSharedPreferences("account",0);
 if(!closing&&wasHostel){
 record(Shutdown.this,"Wi-Fi disconnected");
 sp.edit().putBoolean("lost",true).apply();
 if(allowed(sp)&&sp.getBoolean("wifi",true))sp.edit().putString("note","Waiting for hostel Wi-Fi.").apply();}
 }
 public void onCapabilitiesChanged(Network n,NetworkCapabilities cap){
 if(!n.equals(current)||closing)return;
 SharedPreferences sp=getSharedPreferences("account",0);
 if(cap.hasCapability(16)){
 if(!validated&&matches(n))record(Shutdown.this,"Android: internet available");
 validated=true;
 }else if(validated&&wasHostel){
 validated=false;record(Shutdown.this,"Wi-Fi connected • internet lost");
 if(allowed(sp)&&!sp.getBoolean("manual",false)&&sp.getBoolean("active",false))queue(10000);
 }
 }
 };
 public IBinder onBind(Intent i){return null;}
 final BroadcastReceiver listener=new BroadcastReceiver(){
 public void onReceive(Context c,Intent i){
 if(!Intent.ACTION_SHUTDOWN.equals(i.getAction()))return;
 SharedPreferences sp=getSharedPreferences("account",0);
 closing=true;if(!sp.getBoolean("watch",true)||!sp.getBoolean("active",false))return;
 PendingResult task=goAsync();
 new Thread(()->{
 String event="Shutdown: no matching Wi-Fi";
 try{
 String id=sp.getString("id",""),last=sp.getString("ip","");
 if(!id.matches("[0-9]{8,16}")||last.isEmpty())return;
 ConnectivityManager cm=getSystemService(ConnectivityManager.class);
 Network n=null;
 for(Network x:cm.getAllNetworks()){
 NetworkCapabilities cap=cm.getNetworkCapabilities(x);LinkProperties lp=cm.getLinkProperties(x);
 if(cap==null||!cap.hasTransport(1)||lp==null)continue;
 for(LinkAddress l:lp.getLinkAddresses())if(last.equals(l.getAddress().getHostAddress()))n=x;}
 if(n==null)return;
 event="Shutdown: no reply";
 HttpURLConnection page=open(n,base+"httpclient.html");page.setConnectTimeout(550);page.setReadTimeout(650);
 if(!fingerprint(read(page)).equals(sp.getString("page",""))){event="Shutdown: portal changed";return;}
 HttpURLConnection req=open(n,base+"logout.xml");req.setConnectTimeout(650);req.setReadTimeout(1000);req.setDoOutput(true);req.setRequestMethod("POST");req.setRequestProperty("Content-Type","application/x-www-form-urlencoded");
 try(OutputStream os=req.getOutputStream()){os.write(("mode=193&username="+id+"&a="+System.currentTimeMillis()+"&producttype=2").getBytes("UTF-8"));}
 String response=read(req);
 if(response.toLowerCase(Locale.ROOT).contains("signed out")){
 sp.edit().putBoolean("active",false).commit();event="Shutdown: logout OK";
 }else event="Shutdown: not confirmed";
 }catch(Exception e){event="Shutdown: Wi-Fi unavailable";}
 finally{try{record(Shutdown.this,event);sp.edit().putLong("shutdownTime",System.currentTimeMillis()).commit();}finally{task.finish();}}
 },"MIET-logout").start();
 }};
 public void onCreate(){super.onCreate();
 NotificationManager m=getSystemService(NotificationManager.class);
 m.createNotificationChannel(new NotificationChannel("watch","Optional shutdown sign-out",2));
 PendingIntent switchAction=PendingIntent.getActivity(this,40,new Intent(this,Main.class).setAction(CHANGE_NETWORK),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
 startForeground(12,new Notification.Builder(this,"watch").addAction(new Notification.Action.Builder(android.R.drawable.ic_menu_rotate,"Switch Wi-Fi",switchAction).build()).setSmallIcon(android.R.drawable.stat_notify_sync).setContentTitle("Hostel WiFi").setContentText("Optional shutdown sign-out is on. Tap for settings.").setOngoing(true).setContentIntent(PendingIntent.getActivity(this,0,new Intent(this,Main.class),PendingIntent.FLAG_IMMUTABLE)).build());
 getSystemService(ConnectivityManager.class).registerNetworkCallback(new NetworkRequest.Builder().addTransportType(1).addCapability(12).build(),network,handler);
 IntentFilter filter=new IntentFilter(Intent.ACTION_SHUTDOWN);
 if(Build.VERSION.SDK_INT>=33)registerReceiver(listener,filter,Context.RECEIVER_NOT_EXPORTED);else registerReceiver(listener,filter);
 }
 public int onStartCommand(Intent intent,int flags,int startId){return START_STICKY;}
 public void onDestroy(){handler.removeCallbacksAndMessages(null);getSystemService(ConnectivityManager.class).unregisterNetworkCallback(network);unregisterReceiver(listener);super.onDestroy();}
 }

 public static class Boot extends BroadcastReceiver{
 public void onReceive(Context c,Intent i){
 if(!Intent.ACTION_BOOT_COMPLETED.equals(i.getAction()))return;
 SharedPreferences sp=c.getSharedPreferences("account",0);
 record(c,"Boot completed");syncGuard(c);if(allowed(sp)){sp.edit().putString("note","Waiting for hostel Wi-Fi after restart...").apply();schedule(c,0,0);notifyUser(c,"Checking hostel Wi-Fi after restart...");}
 else notifyUser(c,"Tap to check your connection.");}}
 static String fingerprint(String html)throws Exception{return String.format(Locale.ROOT,"%064x",new java.math.BigInteger(1,java.security.MessageDigest.getInstance("SHA-256").digest(html.getBytes("UTF-8"))));}
 public static class Reconnect extends android.app.job.JobService{
 volatile boolean stopped;
 public boolean onStopJob(android.app.job.JobParameters p){stopped=true;return false;}
 public boolean onStartJob(android.app.job.JobParameters j){
 if(!submitting.compareAndSet(false,true))return false;stopped=false;
 new Thread(()->{
 SharedPreferences sp=getSharedPreferences("account",0);int attempt=j.getExtras()==null?0:j.getExtras().getInt("attempt");
 String note="No MIET connection. Open Hostel WiFi to check.";boolean submitted=false;
 try{
 record(this,attempt==2?"Retry check":"Auto check");String id=sp.getString("who","");
 if(!allowed(sp))return;
 if(attempt==2)sp.edit().putLong("waitUntil",0).apply();
 ConnectivityManager cm=getSystemService(ConnectivityManager.class);Network n=null;String ip="";
 for(Network x:cm.getAllNetworks()){NetworkCapabilities cap=cm.getNetworkCapabilities(x);LinkProperties lp=cm.getLinkProperties(x);
 if(cap==null||!cap.hasTransport(1)||!cap.hasCapability(15)||lp==null)continue;
 for(LinkAddress l:lp.getLinkAddresses()){String h=l.getAddress().getHostAddress();if(h.matches("192[.]168[.](17[6-9]|18[0-9]|19[01])[.][0-9]+")){ip=h;n=x;}}}
 if(n==null){record(this,"No hostel IP yet");throw new IOException();}
 String html=read(open(n,base+"httpclient.html"));
 if(!html.contains("Sign in to access MIET network")||!fingerprint(html).equals(sp.getString("page",""))){note="Portal changed. Auto sign-in skipped for safety.";return;}
 NetworkCapabilities cap=cm.getNetworkCapabilities(n);
 if(cap==null)throw new IOException();
 
 try{HttpURLConnection probe=open(n,"https://1.1.1.1/");probe.setRequestMethod("HEAD");probe.setConnectTimeout(1800);int r=probe.getResponseCode();probe.disconnect();if(r>=200&&r<400){note="Internet reachable. No sign-in needed.";return;}}catch(Exception ignored){}
 if(cap.hasCapability(16)){note="Internet already online. No sign-in needed.";return;}
 if(stopped||!allowed(sp)||!id.equals(sp.getString("who","")))return;
 HttpURLConnection c=open(n,base+"login.xml");c.setDoOutput(true);c.setRequestMethod("POST");c.setRequestProperty("Content-Type","application/x-www-form-urlencoded");
 String secret;
 try{secret=unlock(sp,id);}catch(Exception bad){record(this,"Saved login unreadable");disable(this,sp);note="Saved login could not be read. Set up auto sign-in again.";notifyUser(this,note);return;}
 String data="mode=191&username="+id+"&password="+URLEncoder.encode(secret,"UTF-8")+"&a="+System.currentTimeMillis()+"&producttype=2";
 if(stopped||!allowed(sp)||!id.equals(sp.getString("who","")))return;
 submitted=true;try(OutputStream os=c.getOutputStream()){os.write(data.getBytes("UTF-8"));}
 String xml=read(c);XmlPullParser parser=android.util.Xml.newPullParser();parser.setInput(new StringReader(xml));String code="";
 while(parser.next()!=1)if(parser.getEventType()==2&&"status".equals(parser.getName()))code=parser.nextText();
 if(stopped||!allowed(sp)||!id.equals(sp.getString("who","")))return;
 if("LIVE".equals(code)){
 sp.edit().putString("id",id).putString("ip",ip).putBoolean("verified",false).putBoolean("paused",false).putBoolean("manual",false).putLong("waitUntil",0).putBoolean("active",true).putLong("lastLogin",System.currentTimeMillis()).apply();
 note="Auto sign-in confirmed by MIET.";try{cm.reportNetworkConnectivity(n,true);}catch(Exception ignored){}
 record(this,"MIET accepted • "+ip);
 try{
 Thread.sleep(600);Network target=n;
 java.util.concurrent.FutureTask<Boolean> test=new java.util.concurrent.FutureTask<>(()->{HttpURLConnection probe=open(target,"https://www.google.com/generate_204");try{return probe.getResponseCode()==204;}finally{probe.disconnect();}});
 new Thread(test).start();
 if(test.get(3,java.util.concurrent.TimeUnit.SECONDS)){record(this,"Internet verified • HTTP 204");sp.edit().putBoolean("verified",true).apply();}
 else record(this,"Internet check pending");
 }catch(Exception probeError){record(this,"Website check pending");note="MIET accepted login. Check internet or Private DNS.";}
 }else if(xml.toLowerCase(Locale.ROOT).contains("maximum")){
 if(attempt!=2&&!stopped){sp.edit().putBoolean("nudged",false).putLong("waitUntil",System.currentTimeMillis()+300000).apply();schedule(this,2,300000);note="Login limit reached. One retry around "+new java.text.SimpleDateFormat("HH:mm",Locale.US).format(new Date(System.currentTimeMillis()+300000))+".";}
 else note="Login limit still active. No more retries scheduled.";
 }else note="MIET did not confirm auto sign-in. Check your account.";
 }catch(Exception ex){
 if(!submitted&&!stopped&&(attempt==0||attempt==1)&&ex instanceof IOException&&allowed(sp)){
 record(this,"Portal unreachable • retry queued");
 schedule(this,attempt==0?1:3,attempt==0?15000:45000);note="Waiting for MIET Wi-Fi. Checking again shortly.";}
 else if(!submitted)record(this,"Check stopped • "+ex.getClass().getSimpleName());
 else if(submitted)note="Could not verify auto sign-in. Check connection.";
 }finally{submitting.set(false);syncGuard(this);if(!stopped&&allowed(sp)){record(this,note.startsWith("Login limit")?"Login limit":note.startsWith("Auto sign-in confirmed")||note.startsWith("MIET accepted")?"Auto sign-in OK":note.startsWith("Internet")?"Already online":"Auto check incomplete");sp.edit().putString("note",note).apply();notifyUser(this,note);}jobFinished(j,false);}
 }).start();return true;}
 }
 LinearLayout[] pages=new LinearLayout[4];TextView[] tabs=new TextView[4];
 ScrollView scroll;int selected;TextView summary,homeNote;LinearLayout hero;
 android.graphics.drawable.Drawable glyph(int kind,int color,int size){
 int px=dp(size);android.graphics.Bitmap b=android.graphics.Bitmap.createBitmap(px,px,android.graphics.Bitmap.Config.ARGB_8888);
 android.graphics.Canvas c=new android.graphics.Canvas(b);c.scale(px/24f,px/24f);android.graphics.Paint p=new android.graphics.Paint(1);p.setColor(color);p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(1.9f);p.setStrokeCap(android.graphics.Paint.Cap.ROUND);p.setStrokeJoin(android.graphics.Paint.Join.ROUND);
 if(kind==0){for(int i=0;i<3;i++){float r=5+i*4;c.drawArc(12-r,18-r,12+r,18+r,224,92,false,p);}c.drawCircle(12,18,0.65f,p);}
 if(kind==1){for(int i=0;i<3;i++){int y=5+7*i,x=i==1?15:8;c.drawLine(3,y,x-2.5f,y,p);c.drawLine(x+2.5f,y,21,y,p);c.drawCircle(x,y,2.4f,p);}}
 if(kind==2){c.drawCircle(12,12,9,p);c.drawLine(12,7,12,12,p);c.drawLine(12,12,16,14,p);}
 if(kind==3){c.drawCircle(12,12,9,p);c.drawArc(9,6.7f,15,12.1f,185,255,false,p);c.drawLine(12,12,12,13,p);c.drawPoint(12,16.6f,p);}
 android.graphics.drawable.BitmapDrawable d=new android.graphics.drawable.BitmapDrawable(getResources(),b);d.setBounds(0,0,px,px);return d;}
 void theme(){
 dark=(getResources().getConfiguration().uiMode&android.content.res.Configuration.UI_MODE_NIGHT_MASK)==android.content.res.Configuration.UI_MODE_NIGHT_YES;
 ink=dark?0xffE8F2F6:0xff16334b;
 muted=dark?0xffA3BCC9:0xff3d5668;
 accent=dark?0xff4FE0BE:0xff00735f;
 accentSoft=dark?0x331B5C4C:0xffdff5ed;
 glass=dark?0xE61C3140:0xE8FFFFFF;
 glassBorder=dark?0x335C7A8B:0x2E1B7C6B;
 glassNav=dark?0xF2142530:0xF0FFFFFF;
 danger=dark?0xffFF8E78:0xff9b3427;
 onAccent=dark?0xff0B2420:-1;
 }
 int tone(int c){
 if(!dark)return c;
 if(c==0xff006858||c==0xff006b5b||c==0xff006953||c==0xff00735f)return 0xff109A7E;
 if(c==0xffdfebee||c==0xffdff5ed)return 0x1D3A46;
 if(c==0xfffae7e4||c==0xffffe2d7||c==0xffffdfd8||c==0xffffded7||c==0xffffe1d7)return 0x3C2420;
 if(c==0xff435a6b||c==0xff214463||c==0xff18465c)return 0x1F3946;
 if(c==0xffd6f3e9)return 0xCC123F35;
 if(c==0xffffefc9)return 0xCC3A2C12;
 if(c==0xffe0edf9)return 0xCC173246;
 return c;}
 int bannerInk(int fg){
 if(!dark)return fg;
 if(fg==0xff004d3d||fg==0xff006953)return 0xff5FE8C8;
 if(fg==0xff8e391f||fg==0xff92271d||fg==0xff96281b||fg==0xff9b3427)return 0xffFF9B85;
 if(fg==0xff854300)return 0xffFFC46B;
 if(fg==0xff18465c||fg==0xff214463)return 0xff9FD8F0;
 return fg;}
 android.graphics.drawable.Drawable backdrop(){
 android.graphics.drawable.GradientDrawable base=new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TL_BR,new int[]{dark?0xff0B1620:0xffF3F9FA,dark?0xff102330:0xffEAF4F5,dark?0xff0E1E2A:0xffEDF7F1});
 android.graphics.drawable.GradientDrawable g1=new android.graphics.drawable.GradientDrawable();g1.setGradientType(android.graphics.drawable.GradientDrawable.RADIAL_GRADIENT);g1.setColors(new int[]{dark?0x2429B89F:0x2A13C7A8,0x00000000});
 g1.setGradientCenter(.85f,.12f);g1.setGradientRadius(dp(460));
 android.graphics.drawable.GradientDrawable g2=new android.graphics.drawable.GradientDrawable();g2.setGradientType(android.graphics.drawable.GradientDrawable.RADIAL_GRADIENT);g2.setColors(new int[]{dark?0x1F2F7FA8:0x248ED8EA,0x00000000});
 g2.setGradientCenter(.10f,.82f);g2.setGradientRadius(dp(420));
 return new android.graphics.drawable.LayerDrawable(new android.graphics.drawable.Drawable[]{base,g1,g2});}
 void section(int index,String title){
 box=pages[index];TextView top=label("MIET   /   HOSTEL NETWORK",12);top.setLetterSpacing(.14f);top.setTextColor(accent);
 TextView heading=label(title,30);heading.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);heading.setPadding(0,0,0,dp(8));}
 void begin(){
 theme();
 int idle=dark?0xff8DA7B6:0xff40596b;
 for(int i=0;i<4;i++){glyphOn[i]=glyph(i,accent,24);glyphOff[i]=glyph(i,idle,24);}
 LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setBackground(backdrop());
 scroll=new ScrollView(this);scroll.setDefaultFocusHighlightEnabled(false);scroll.setFillViewport(true);scroll.setBackgroundColor(0);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
 LinearLayout nav=new LinearLayout(this);nav.setBackgroundColor(glassNav);nav.setPadding(dp(8),dp(10),dp(8),dp(12));nav.setElevation(dp(6));root.addView(nav);
 int w=getResources().getConfiguration().screenWidthDp;int margin=w<360?12:w<600?18:28;
 for(int i=0;i<4;i++){
 LinearLayout page=pages[i]=new LinearLayout(this);page.setOrientation(1);page.setFocusableInTouchMode(true);page.setDefaultFocusHighlightEnabled(false);page.setBackgroundColor(0);page.setPadding(dp(margin),dp(26),dp(margin),dp(20));
 TextView item=tabs[i]=new TextView(this);item.setText(new String[]{"Home","Settings","History","Help"}[i]);item.setGravity(17);item.setTextSize(13);item.setMinWidth(0);item.setCompoundDrawablePadding(dp(5));nav.addView(item,new LinearLayout.LayoutParams(0,dp(58),1));final int k=i;item.setOnClickListener(v->go(k));
 }
 setContentView(root);section(0,"Hostel WiFi");}
 void go(int page){
 selected=page;
 if(page==2)historyPage();
 if(pw!=null&&page!=0){pw.setText("");showPass.setChecked(false);getSystemService(android.view.inputmethod.InputMethodManager.class).hideSoftInputFromWindow(pw.getWindowToken(),0);}
 scroll.removeAllViews();scroll.addView(pages[page]);scroll.scrollTo(0,0);pages[page].requestFocus();
 int idle=dark?0xff8DA7B6:0xff40596b;
 for(int i=0;i<4;i++){boolean on=page==i;tabs[i].setTextColor(on?accent:idle);tabs[i].setSelected(on);tabs[i].setCompoundDrawables(null,on?glyphOn[i]:glyphOff[i],null,null);tabs[i].setBackground(touch(on?accentSoft:-2,15));}
 }
 public void onBackPressed(){if(selected!=0)go(0);else super.onBackPressed();}
 void card(String title,String desc){
 LinearLayout previous=box;LinearLayout item=add(new LinearLayout(this));item.setOrientation(1);item.setBackground(panel(-1,20));item.setElevation(dp(2));item.setPadding(dp(16),dp(14),dp(16),dp(8));box=item;
 label(title,17).setTypeface(android.graphics.Typeface.DEFAULT_BOLD);TextView d=label(desc,15);d.setTextColor(muted);d.setLineSpacing(dp(3),1);box=previous;}
 void historyPage(){
 pages[2].removeAllViews();section(2,"Login history");
 label("Last 96 events on this tablet. Times in brackets show how long Android had been running.",14);
 String entries=prefs.getString("events","");
 if(entries.isEmpty())card("No activity yet","Sign-ins and connection checks will appear here.");
 else for(String line:entries.split("\\n")){
 String[] parts=line.split("   ",2);String name=parts.length==2?parts[1]:line;
 int k=name.indexOf(" (+");card(k>0?name.substring(0,k):name,(parts.length==2?parts[0]:"")+(k>0?"   "+name.substring(k):""));}
 if(!entries.isEmpty())button("Clear history",0xff435a6b,5).setOnClickListener(v->new AlertDialog.Builder(this).setTitle("Clear login history?").setMessage("This only removes the activity list from this tablet.").setPositiveButton("Clear",(d,w)->{prefs.edit().remove("events").apply();go(2);}).setNegativeButton("Cancel",null).show());
 box=pages[0];}
 void helpPage(){
 section(3,"Help");
 card("Getting started","Join a trusted MIET network in Android Wi-Fi settings. Enter your roll number and Wi-Fi password on Home. Tick Save for auto sign-in to save your login only after MIET accepts it. Leave it off on shared tablets.");
 card("Use your account on a laptop","Tap Sign out. Wait for Signed out, then log in on the laptop. Leave Pause checked. Sign out on your laptop before tapping Resume saved login here.");
 card("Another user on this tablet","Switch account signs out and forgets the previous login. Enter your own credentials. Save a password only on a device you trust.");
 card("Changing rooms","Use Switch Wi-Fi on Home or in the notification before leaving your current network. It signs out first, then opens Android settings. Select another hostel network. Switching directly in Android may leave the old session active.");
 card("Reading History","Wi-Fi disconnected means the link dropped. Internet lost means Wi-Fi remained connected. MIET accepted is the portal response. HTTP 204 confirms the tablet reached a website. These events cannot identify a power outage by themselves.");
 card("After a power cut","Keep Auto sign-in and When Wi-Fi returns enabled. Android must rejoin a saved network. The app checks internet access before sending a login. At sign-out, choose whether to pause automatic login.");
 card("Battery and background","No always-on background service by default. Android runs a lightweight check about every 15 minutes while auto recovery is on, plus an instant check while the app is open. Sign out before shutdown is optional and keeps a silent notification active when enabled.");
 card("Maximum login limit","A previous session may still be active. Auto sign-in schedules one retry after about 5 minutes. This is not a guaranteed expiry time. Ask hostel IT to clear a stuck session.");
 card("Connected but websites fail","Tap Check connection. If MIET signed you in but websites still fail, check Private DNS in Android settings. A direct connection can work while website names fail to resolve.");
 card("Privacy and security","MIET uses unencrypted HTTP. Only sign in on trusted hostel Wi-Fi. The app encrypts saved passwords using Android Keystore. Disable Auto sign-in to remove the password. Internet checks contact Google and Cloudflare.");
 button("Open Android Wi-Fi settings",0xff214463,5).setOnClickListener(v->openWifi());}

 Switch auto,wifi,watch;
 TextView note;
 static void syncGuard(Context c){
 SharedPreferences sp=c.getSharedPreferences("account",0);
 guard(c,sp.getBoolean("watch",false));
 schedulePeriodic(c);
 }
 Switch option(String title,String detail,boolean checked){
 LinearLayout row=add(new LinearLayout(this));row.setOrientation(1);row.setPadding(dp(15),dp(9),dp(15),dp(14));row.setBackground(touch(-1,20));row.setElevation(dp(2));
 Switch toggle=new Switch(this);toggle.setText(title);toggle.setTextSize(17);toggle.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);toggle.setTextColor(ink);toggle.setMinHeight(dp(48));toggle.setSwitchPadding(dp(10));toggle.setChecked(checked);
 toggle.setThumbTintList(new android.content.res.ColorStateList(new int[][]{new int[]{android.R.attr.state_checked},new int[]{}},new int[]{accent,dark?0xff627D8B:0xff78909c}));
 toggle.setTrackTintList(new android.content.res.ColorStateList(new int[][]{new int[]{android.R.attr.state_checked},new int[]{}},new int[]{dark?0x334FE0BE:0xff9cdbcd,dark?0x33425A68:0xffdfe8ed}));
 row.addView(toggle,new LinearLayout.LayoutParams(-1,-2));
 TextView hint=new TextView(this);hint.setText(detail);hint.setTextColor(muted);hint.setTextSize(14);hint.setLineSpacing(dp(3),1);row.addView(hint);
 row.setOnClickListener(v->toggle.performClick());return toggle;
 }
 Button link(LinearLayout parent,String name){
 boolean primary=name.startsWith("Check");
 Button btn=new Button(this);btn.setText(name);btn.setElevation(0);btn.setStateListAnimator(null);btn.setAllCaps(false);btn.setTextSize(15);btn.setPadding(dp(5),dp(8),dp(5),dp(8));btn.setMinWidth(0);btn.setMinHeight(dp(52));
 btn.setBackground(touch(primary?0xff006b5b:0xffdfebee,16));btn.setTextColor(primary?onAccent:ink);
 LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.setMargins(dp(4),0,dp(4),0);parent.addView(btn,p);return btn;}

 final SharedPreferences.OnSharedPreferenceChangeListener observer=(sp,k)->{
 if(this.visible&&"events".equals(k)&&selected==2)historyPage();if(!this.visible||!"note".equals(k))return;
 refreshAuto();
 String value=sp.getString("note","");
 if(!value.isEmpty()&&!value.startsWith("Wi-Fi is back")&&!value.startsWith("Checking saved")){
 box.postDelayed(()->{if(!this.busy&&this.visible&&pw.length()==0)runAction(0);},1000);}
 };
 void refreshAuto(){
 auto.setChecked(prefs.contains("sealed"));boolean paused=prefs.getBoolean("paused",false)&&auto.isChecked();
 wifi.setEnabled(auto.isChecked());if(wifi.isChecked()!=(auto.isChecked()&&prefs.getBoolean("wifi",true))){syncing=true;wifi.setChecked(auto.isChecked()&&prefs.getBoolean("wifi",true));syncing=false;}
 String detail=paused?"Paused for this tablet. Resume on Home.":prefs.getString("note","");summary.setText(paused?"Auto sign-in paused   ›\nSaved login retained on this tablet.":"Automatic sign-in    "+(auto.isChecked()?"On":"Off")+"       ›\n"+(auto.isChecked()?(wifi.isChecked()?"After restart and Wi-Fi recovery":"After restart only"):"Tap to set up automatic login"));
 boolean warn=detail.startsWith("Checking saved")||detail.startsWith("Login limit")||detail.startsWith("Could not")||detail.startsWith("Waiting for")||detail.startsWith("Portal changed")||detail.startsWith("Wi-Fi is back")||detail.startsWith("MIET accepted")||detail.startsWith("MIET did");
 homeNote.setText(detail);homeNote.setVisibility(warn?View.VISIBLE:View.GONE);homeNote.removeCallbacks(countdown);if(visible)countdown.run();
 note.setText(detail);note.setVisibility(detail.isEmpty()||detail.startsWith("Auto sign-in confirmed")||detail.startsWith("Internet ")?View.GONE:View.VISIBLE);}
 void configure(){
 if(busy){refreshAuto();return;}
 if(!auto.isChecked()){if(manualEntry.getVisibility()==View.VISIBLE||resume.getVisibility()==View.VISIBLE)form(true);user.setEnabled(true);manualEntry.setVisibility(View.GONE);resume.setVisibility(View.GONE);disable(this,prefs);if(login.getVisibility()==View.VISIBLE)remember.setVisibility(View.VISIBLE);syncGuard(this);getSystemService(NotificationManager.class).cancel(1);refreshAuto();return;}
 auto.setChecked(false);
 if(!canRelease){go(0);Toast.makeText(this,"Sign in first, then enable auto sign-in.",1).show();return;}
 String id=user.getText().toString().trim();
 if(!id.matches("[0-9]{8,16}")){go(0);user.setError("Enter your roll number");user.requestFocus();return;}
 EditText secret=new EditText(this);secret.setInputType(129);secret.setHint("Wi-Fi password");secret.setSaveEnabled(false);secret.setImportantForAutofill(8);
 AlertDialog d=new AlertDialog.Builder(this).setTitle("Auto sign-in for "+id).setMessage("Sign in after restart or when hostel Wi-Fi returns. You can turn off Wi-Fi recovery separately. One retry after 5 minutes if limited. The password is encrypted on this device but sent over HTTP. Enable only on trusted hostel Wi-Fi.").setView(secret).setNegativeButton("Cancel",null).setPositiveButton("Enable",(dialog,w)->{
 String value=secret.getText().toString();secret.setText("");
 if(value.isEmpty()||!prefs.contains("page")){note.setVisibility(View.VISIBLE);note.setText("Enter a password on MIET Wi-Fi first.");return;}
 try{save(prefs,id,value);prefs.edit().putString("note","Enabled. Checking MIET connection...").apply();syncGuard(this);schedule(this,0,1000);refreshAuto();}
 catch(Exception ex){disable(this,prefs);note.setVisibility(View.VISIBLE);note.setText("Could not save login securely.");}
 }).create();d.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);d.show();}
 TextView info; ProgressBar progress; CheckBox showPass; boolean visible; int retries; int cycle;
 void recheck(){
 int current=cycle;
 if(++retries<=4)box.postDelayed(()->{if(current==cycle&&visible&&!busy&&pw.length()==0)runAction(0);},retries*6000L);
 }
 android.graphics.drawable.GradientDrawable panel(int color,int radius){
 android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable();d.setCornerRadius(dp(radius));
 if(color==-1){d.setColor(glass);d.setStroke(dp(1),glassBorder);}
 else if(color==-2){d.setColor(0);}
 else{d.setColor((color&0x00FFFFFF)|(dark?0xDC:0xDE)<<24);d.setStroke(dp(1),dark?0x336E8899:0x2694B8B0);}
 return d;}
 android.graphics.drawable.Drawable touch(int color,int radius){
 android.graphics.drawable.GradientDrawable mask=new android.graphics.drawable.GradientDrawable();mask.setCornerRadius(dp(radius));mask.setColor(-1);
 return new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(dark?0x2E4FE0BE:0x1F00735F),panel(color,radius),mask);}
 void field(EditText e){android.graphics.drawable.GradientDrawable d=panel(-1,16);d.setStroke(dp(1),dark?0x335A788A:0xffC3D3DF);e.setBackground(d);e.setTypeface(android.graphics.Typeface.DEFAULT);e.setPadding(dp(16),dp(14),dp(16),dp(14));e.setTextColor(ink);e.setHintTextColor(muted);e.setSingleLine();}
 int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 <T extends View>T add(T v){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(12);box.addView(v,p);return v;}
 TextView label(String s,int size){TextView t=add(new TextView(this));t.setTextSize(size);t.setTextColor(ink);t.setText(s);return t;}
 Button button(String s,int color,int action){
 int c=tone(color);Button b=add(new Button(this));b.setText(s);b.setAllCaps(false);
 boolean primary=(color==0xff006858||color==0xff006b5b);
 b.setTextColor(primary?onAccent:ink);b.setBackground(touch(c,16));b.setMinHeight(dp(54));b.setTextSize(17);
 b.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);b.setStateListAnimator(null);b.setElevation(0);b.setOnClickListener(v->runAction(action));return b;}
 public void onCreate(Bundle b){super.onCreate(b);theme();if(Build.VERSION.SDK_INT>=29)getWindow().getDecorView().setForceDarkAllowed(false);getWindow().setStatusBarColor(dark?0xff0B1620:0xff102c42);getWindow().setNavigationBarColor(dark?0xff0B1620:0xff102c42);
 prefs=getSharedPreferences("account",0);
 begin();
 hero=add(new LinearLayout(this));hero.setOrientation(1);hero.setPadding(dp(18),dp(18),dp(18),dp(10));hero.setElevation(dp(3));box=hero;
 status=label("Checking Wi-Fi...",24);status.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
 progress=add(new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal));progress.setIndeterminate(true);
 progress.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(accent));
 status.setCompoundDrawablePadding(dp(10));status.setAccessibilityLiveRegion(1);
 result=label("",16);result.setAccessibilityLiveRegion(1);result.setLineSpacing(dp(5),1);
 info=label("",14);info.setTextColor(muted);box=pages[0];
 homeNote=label("",14);homeNote.setVisibility(View.GONE);
 resume=button("Resume saved login",0xff006858,5);
 resume.setVisibility(View.GONE);
 resume.setOnClickListener(v->{
 if(busy||!prefs.contains("sealed"))return;
 boolean retry=allowed(prefs)&&prefs.getString("note","").startsWith("Login limit");
 new AlertDialog.Builder(this).setTitle(retry?"Retry saved login?":"Resume saved login?").setMessage(retry?"Use your saved login once on this Wi-Fi. Sign out on your other device first. This cannot close a previous session.":"Sign out on the laptop first. This will use "+prefs.getString("who","")+" and turn automatic sign-in back on.")
 .setNegativeButton("Cancel",null).setPositiveButton(retry?"Retry":"Resume",(d,w)->{
 if(busy||submitting.get())return;
 prefs.edit().putBoolean("paused",false).putBoolean("manual",false).putLong("waitUntil",0).putString("note","Checking saved login...").apply();
 manualEntry.setVisibility(View.GONE);resume.setVisibility(View.GONE);schedule(this,retry?2:0,0);refreshAuto();}).show();});
 manualEntry=button("Enter a different password",0xffdfebee,5);
 manualEntry.setTextColor(ink);manualEntry.setVisibility(View.GONE);
 manualEntry.setOnClickListener(v->{if(busy)return;
 resume.setVisibility(View.GONE);manualEntry.setVisibility(View.GONE);form(true);
 remember.setVisibility(View.GONE);user.setText(prefs.getString("who",""));user.setEnabled(false);
 result.setText("A successful sign-in will update the password saved on this tablet.");pw.requestFocus();});
 user=add(new EditText(this));user.setInputType(2);field(user);user.setHint("Roll number");user.setSaveEnabled(false);user.setText(prefs.getString("id",""));
 pw=add(new EditText(this));pw.setInputType(129);pw.setSaveEnabled(false);pw.setImportantForAutofill(8);field(pw);pw.setHint("Wi-Fi password");pw.setImeOptions(6);
 pw.setOnEditorActionListener((v,i,k)->{if(i==6){runAction(1);return true;}return false;});
 showPass=add(new CheckBox(this));showPass.setText("Show password");showPass.setTextColor(ink);showPass.setMinHeight(dp(44));showPass.setOnCheckedChangeListener((v,on)->{
 pw.setTransformationMethod(on?null:android.text.method.PasswordTransformationMethod.getInstance());pw.setSelection(pw.length());});
 pw.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence c,int a,int b,int d){}public void onTextChanged(CharSequence c,int a,int b,int d){}public void afterTextChanged(android.text.Editable e){if(e.length()>0)getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);}});
 remember=add(new CheckBox(this));remember.setText("Save for auto sign-in on this tablet");remember.setTextColor(ink);remember.setMinHeight(dp(44));remember.setSaveEnabled(false);
 remember.setOnClickListener(v->{if(remember.isChecked()){remember.setChecked(false);new AlertDialog.Builder(this).setTitle("Save this login?").setMessage("Only on a personal tablet. The password is encrypted here after a successful login. MIET uses unencrypted HTTP. Auto sign-in runs after restart or Wi-Fi recovery.").setNegativeButton("Cancel",null).setPositiveButton("Save after login",(d,w)->remember.setChecked(true)).show();}});
 login=button("Sign in",0xff006858,1);out=button("Sign out on this tablet",0xfffae7e4,2);
 
 out.setTextColor(danger); LinearLayout actions=add(new LinearLayout(this));actions.setOrientation(0);
 check=link(actions,"Check connection");check.setOnClickListener(v->runAction(0));
 change=link(actions,"Switch Wi-Fi");change.setOnClickListener(v->chooseNetwork());
 summary=label("",15);summary.setBackground(touch(-1,20));summary.setElevation(dp(2));summary.setPadding(dp(16),dp(16),dp(16),dp(16));summary.setLineSpacing(dp(6),1);summary.setOnClickListener(v->go(1));
 account=button("Switch account",0xffdfebee,5);account.setTextColor(ink);account.setOnClickListener(v->accountDialog());account.setVisibility(View.GONE);
 section(1,"Settings");
 auto=option("Auto sign-in","Save your login on this tablet. After a restart, sign in automatically once Android unlocks.",prefs.contains("sealed"));
 auto.setOnClickListener(v->configure());
 wifi=option("When Wi-Fi returns","Battery-friendly: while Auto sign-in is on, Android checks about every 15 minutes and immediately when this app is open. After a power cut, Android must reconnect to hostel Wi-Fi first.",prefs.getBoolean("wifi",true));
 wifi.setOnCheckedChangeListener((v,on)->{if(syncing)return;prefs.edit().putBoolean("wifi",on).apply();syncGuard(this);refreshAuto();});
 watch=option("Sign out before shutdown","Optional. Keeps a silent notification active so the Android power menu can free your login slot while Wi-Fi is available. Off by default to save battery.",prefs.getBoolean("watch",false));
 watch.setOnCheckedChangeListener((v,on)->{prefs.edit().putBoolean("watch",on).apply();syncGuard(this);});
 note=label("",14);note.setTextColor(accent);refreshAuto();syncGuard(this);
card("Battery and background","No always-on background service by default. With Auto sign-in and When Wi-Fi returns on, Android runs one lightweight check about every 15 minutes plus an instant check while the app is open. Turn on Sign out before shutdown only if you need power-menu sign-out; that option keeps a silent notification active.");
 button("Switch or forget account",0xff435a6b,5).setOnClickListener(v->accountDialog());
 helpPage();box=pages[0];go(0);
 if(Build.VERSION.SDK_INT>=33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0 && !prefs.contains("asked")){prefs.edit().putBoolean("asked",true).apply();requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},5);}
 form(false);}
 boolean busy;
 void form(boolean show){
 for(View v:new View[]{user,pw,showPass,remember,login}) v.setVisibility(show?View.VISIBLE:View.GONE);
 if(!show){user.setEnabled(true);pw.setError(null);user.setError(null);remember.setChecked(false);pw.setText("");showPass.setChecked(false);}
 }
 protected void onResume(){super.onResume();
 if(CHANGE_NETWORK.equals(getIntent().getAction())){
 setIntent(new Intent(this,Main.class));pendingSwitch=true;go(0);pw.setText("");}
 prefs.registerOnSharedPreferenceChangeListener(observer);visible=true;
 if(!uiHandlerRegistered){try{getSystemService(ConnectivityManager.class).registerNetworkCallback(new NetworkRequest.Builder().addTransportType(1).addCapability(12).build(),uiNetwork,uiHandler);uiHandlerRegistered=true;}catch(Exception ignored){}}
 refreshAuto();if(!busy&&pw.length()==0){retries=0;runAction(0);}}
 protected void onPause(){homeNote.removeCallbacks(countdown);uiHandler.removeCallbacksAndMessages(null);pendingSwitch=false;prefs.unregisterOnSharedPreferenceChangeListener(observer);visible=false;showPass.setChecked(false);if(uiHandlerRegistered){try{getSystemService(ConnectivityManager.class).unregisterNetworkCallback(uiNetwork);}catch(Exception ignored){}uiHandlerRegistered=false;}super.onPause();}
 void banner(String text,int fg,int bg){int f=bannerInk(fg);status.setText(text.replace("✓   ","").replace("!   ",""));status.setTextColor(f);hero.setBackground(panel(tone(bg),22));status.setCompoundDrawables(glyph(0,f,31),null,null,null);}
 void render(int action,String message,String ip,boolean online,boolean signed,boolean off,boolean direct){
 if(isDestroyed())return;
 progress.setVisibility(View.GONE);
 info.setText((ip.isEmpty()?"No hostel connection":"Wi-Fi   "+ip)+"    •    Checked "+new java.text.SimpleDateFormat("HH:mm:ss",Locale.US).format(new Date()));
 boolean previous=ip.equals(prefs.getString("ip",""));
 boolean known=previous&&prefs.getBoolean("active",false);
 boolean loggedOut=off||(!online&&previous&&!known&&message.isEmpty());
 boolean failed=action!=0&&!signed&&!off;
 boolean showForm=false;
 out.setVisibility(View.GONE);form(false);
 boolean recent=known&&System.currentTimeMillis()-prefs.getLong("lastLogin",0)<90000;
 if(ip.isEmpty()){
 banner("!   Connect to Wi-Fi",0xff8e391f,0xffffe2d7);
 result.setText("Join the MIET hostel network, then tap Check connection.");
 }else if(failed){
 banner(message.toLowerCase(Locale.ROOT).contains("maximum")?"!   Login limit reached":action==1?"!   Sign-in not confirmed":"!   Sign-out not confirmed",0xff92271d,0xffffdfd8);
 result.setText(message);showForm=!online;out.setVisibility(View.VISIBLE);
 }else if(signed||known&&(online||direct||recent)){
 user.setText(prefs.getString("id",""));
 banner("✓   Signed in",0xff004d3d,0xffd6f3e9);
 result.setText("Roll number   "+user.getText()+"\n"+(online?"Internet is working.":direct?"Internet reachable. Website check pending. DNS may be slow.":"MIET accepted your login. Waiting for internet."));
 out.setVisibility(View.VISIBLE);
  if(!online)recheck();
 }else if(!online&&!direct&&!off&&prefs.getString("note","").startsWith("Login limit")){
 banner("!   Login limit reached",0xff92271d,0xffffdfd8);
 boolean waiting=allowed(prefs)&&prefs.getLong("waitUntil",0)>System.currentTimeMillis();
 String last=prefs.getString("ip","");
 result.setText((!last.isEmpty()&&!last.equals(ip)?"Your IP changed since the last login. ":"")+"MIET may still be counting the previous session. "+(waiting?"Stay on this Wi-Fi for the scheduled retry.":"If the limit persists, ask hostel IT to disconnect the old session."));
 showForm=!waiting;
 }else if(loggedOut){
 banner("!   Signed out",0xff96281b,0xffffded7);
 result.setText(online?"MIET confirmed sign-out. Internet still responds. Check again.":"Enter your password to get back online.");
 showForm=true;
 }else if(online||direct){
 banner("✓   Internet online",0xff004d3d,0xffd6f3e9);
 result.setText(online?"Internet is working. Confirm your roll number before signing out.":"Internet reachable. Website check pending. Check Private DNS.");
 user.setVisibility(View.VISIBLE);out.setVisibility(View.VISIBLE);
 }else{
 banner(message.isEmpty()?"!   No internet detected":"!   Portal unavailable",0xff854300,0xffffefc9);
 result.setText(message.isEmpty()?"Check your connection or sign in below.":message);
 showForm=message.isEmpty();if(showForm)out.setVisibility(View.VISIBLE);
 }
 if(showForm){form(true);if(prefs.contains("sealed"))remember.setVisibility(View.GONE);}
 if(prefs.getString("id","").isEmpty()&&!online&&!direct&&!ip.isEmpty()&&message.isEmpty()&&!off){
 banner("Sign in to MIET",0xff18465c,0xffe0edf9);result.setText("Enter your own roll number and Wi-Fi password. Only use trusted hostel Wi-Fi. MIET uses HTTP.");out.setVisibility(View.GONE);}
 if(showForm&&!known)out.setVisibility(View.GONE);
 boolean pausedForm=showForm&&prefs.contains("sealed")&&prefs.getBoolean("paused",false)&&!failed;
 if(pausedForm){form(false);result.setText("Auto sign-in is paused. Sign out on your other device before resuming here.");}
 boolean retryForm=showForm&&!failed&&allowed(prefs)&&prefs.getString("note","").startsWith("Login limit");
 if(retryForm)form(false);
 resume.setText(retryForm?"Retry saved login":"Resume saved login");
 manualEntry.setVisibility(pausedForm?View.VISIBLE:View.GONE);
 resume.setVisibility(pausedForm||retryForm?View.VISIBLE:View.GONE);account.setVisibility(prefs.getString("id","").isEmpty()?View.GONE:View.VISIBLE);
 out.setText(showForm?"Sign out on this connection":"Sign out");
 if(action!=0&&visible)Toast.makeText(this,status.getText(),Toast.LENGTH_SHORT).show();
 canRelease=known&&(online||signed||direct)&&!off;refreshAuto();change.setEnabled(true);busy=false;auto.setEnabled(true);login.setEnabled(true);out.setEnabled(true);check.setEnabled(true);
 if(pendingSwitch&&visible){pendingSwitch=false;chooseNetwork();}
 }
 void openWifi(){try{startActivity(new Intent(android.provider.Settings.ACTION_WIFI_SETTINGS));}catch(Exception ex){result.setText("Open Android Settings, then choose Wi-Fi.");}}
 void chooseNetwork(){
 if(busy)return;
 if(allowed(prefs)&&prefs.getLong("waitUntil",0)>System.currentTimeMillis()){
 new AlertDialog.Builder(this).setTitle("A retry is scheduled").setMessage("Changing networks may leave the old session active. Stay here for the retry, or pick another MIET network if this Wi-Fi is unavailable.").setNegativeButton("Stay here",null).setPositiveButton("Choose Wi-Fi",(d,w)->openWifi()).show();return;}
 String next=allowed(prefs)&&prefs.getBoolean("wifi",true)?"The app will check the new connection and sign in if needed.":"Return here to sign in, or enable automatic Wi-Fi recovery first.";
 new AlertDialog.Builder(this).setTitle("Switch hostel Wi-Fi").setMessage((canRelease?"First we’ll sign out on this connection. ":"")+"Choose another MIET network in Android settings. "+next)
 .setNegativeButton("Cancel",null).setPositiveButton(canRelease?"Sign out & choose":"Choose Wi-Fi",(d,w)->{if(canRelease)execute(3,prefs.getString("id",""),"");else openWifi();}).show();}
 void runAction(int a){if(busy)return;String u=user.getText().toString().trim(),p=pw.getText().toString();
 if(a!=0&&!u.matches("[0-9]{8,16}")){user.setError("Enter your roll number (8–16 digits)");user.requestFocus();return;}
 if(a==1&&p.isEmpty()){pw.setError("Enter your Wi-Fi password");pw.requestFocus();return;}
 if(a==2){
 AlertDialog.Builder dialog=new AlertDialog.Builder(this).setTitle("Sign out "+u+"?").setNegativeButton("Cancel",null);
 if(prefs.contains("sealed")){
 CheckBox pause=new CheckBox(this);pause.setText("Pause auto sign-in for laptop use");pause.setChecked(true);
 dialog.setMessage("Your login stays saved. Keep this checked to stay signed out until you resume. Uncheck to sign in again after restart or Wi-Fi recovery.").setView(pause)
 .setPositiveButton("Sign out",(d,w)->execute(pause.isChecked()?2:6,u,""));
 }else dialog.setMessage("You can use this account on another device after sign-out.").setPositiveButton("Sign out",(d,w)->execute(2,u,""));
 dialog.show();return;}
 if(a==1&&prefs.contains("sealed")&&!u.equals(prefs.getString("who",""))){user.setError("Use Switch account to remove the previous login first.");return;}
 execute(a,u,a==1?p:"");}
 static HttpURLConnection open(Network n,String url)throws Exception{HttpURLConnection c=(HttpURLConnection)n.openConnection(new URL(url));c.setConnectTimeout(3000);c.setReadTimeout(3500);c.setUseCaches(false);c.setInstanceFollowRedirects(false);return c;}
 static String read(HttpURLConnection c)throws Exception{try(Scanner s=new Scanner(c.getInputStream(),"UTF-8")){return s.useDelimiter("\\A").next();}finally{c.disconnect();}}
 void execute(int operation,String u,String p){if(operation!=0&&submitting.get()){Toast.makeText(this,"Auto sign-in is finishing. Try again shortly.",0).show();return;}
 final boolean replacing=operation==4,switching=operation==3,saveAfter=operation==1&&remember.isChecked();final int a=switching||replacing||operation==6?2:operation;
 manualEntry.setVisibility(View.GONE);resume.setVisibility(View.GONE);account.setVisibility(View.GONE);change.setEnabled(false);cycle++;if(a!=0){prefs.edit().putBoolean("paused",!switching&&operation!=6).putBoolean("manual",a==2).putLong("waitUntil",0).apply();retries=0;getSystemService(NotificationManager.class).cancel(1);stopJobs(this);prefs.edit().remove("note").apply();refreshAuto();}busy=true;auto.setEnabled(false);progress.setVisibility(View.VISIBLE);info.setText("");out.setVisibility(View.GONE);
 getSystemService(android.view.inputmethod.InputMethodManager.class).hideSoftInputFromWindow(pw.getWindowToken(),0);pages[selected].requestFocus();banner(a==1?"Signing in...":a==2?"Signing out...":"Checking Wi-Fi...",0xff214463,0xffe0edf9);
 result.setText("");login.setEnabled(false);out.setEnabled(false);check.setEnabled(false);form(false);
 new Thread(()->{String msg="",ip="";boolean online=false,signed=false,off=false,direct=false;
 try{ConnectivityManager cm=getSystemService(ConnectivityManager.class);Network n=null;
 for(Network x:cm.getAllNetworks()){NetworkCapabilities cap=cm.getNetworkCapabilities(x);LinkProperties lp=cm.getLinkProperties(x);if(cap!=null&&cap.hasTransport(1)&&lp!=null)for(LinkAddress l:lp.getLinkAddresses()){String h=l.getAddress().getHostAddress();if(h.matches("192[.]168[.](17[6-9]|18[0-9]|19[01])[.][0-9]+")){ip=h;n=x;}}}
 if(n==null)throw new IOException("Connect to MIET hostel Wi-Fi first.");
 
 if((switching||replacing)&&(!ip.equals(prefs.getString("ip",""))||!prefs.getBoolean("active",false)))throw new IOException("Connection changed");
 String page=read(open(n,base+"httpclient.html"));if(!page.contains("Sign in to access MIET network"))throw new IOException("MIET page not recognized. Nothing submitted.");
 if(!prefs.contains("sealed"))prefs.edit().putString("page",fingerprint(page)).apply();
 if(a!=0){
 HttpURLConnection c=open(n,base+(a==1?"login":"logout")+".xml");c.setDoOutput(true);c.setRequestMethod("POST");c.setRequestProperty("Content-Type","application/x-www-form-urlencoded");
 String data="mode="+(a==1?"191":"193")+"&username="+u+(a==1?"&password="+URLEncoder.encode(p,"UTF-8"):"")+"&a="+System.currentTimeMillis()+"&producttype=2";
 try(OutputStream os=c.getOutputStream()){os.write(data.getBytes("UTF-8"));}
 XmlPullParser parser=android.util.Xml.newPullParser();parser.setInput(new StringReader(read(c)));String code="";
 while(parser.next()!=1)if(parser.getEventType()==2){if("message".equals(parser.getName()))msg=parser.nextText();else if("status".equals(parser.getName()))code=parser.nextText();}
 if(a==1&&code.equals("LIVE")){if(saveAfter||prefs.contains("sealed")){
 if(!u.equals(prefs.getString("who",u)))disable(this,prefs);
 else try{save(prefs,u,p);}catch(Exception ex){disable(this,prefs);}
 }signed=true;prefs.edit().putString("id",u).putString("ip",ip).putLong("lastLogin",System.currentTimeMillis()).putBoolean("verified",false).putBoolean("paused",false).putBoolean("manual",false).putLong("waitUntil",0).putBoolean("active",true).apply();msg="Signed in as "+u+".";}
 else if(a==2&&code.equals("LOGIN")&&msg.toLowerCase(Locale.ROOT).contains("signed out")){off=true;prefs.edit().putString("ip",ip).putBoolean("active",false).apply();}
 else if(msg.isEmpty())msg="No confirmation from MIET. Check your connection.";
 if(msg.toLowerCase(Locale.ROOT).contains("maximum"))msg+="\nAn older session may still be active on another IP. Wait for expiry or ask hostel IT to disconnect it.";
 record(this,signed?"Sign-in OK":off?"Sign-out acknowledged":msg.toLowerCase(Locale.ROOT).contains("maximum")?"Login limit":"Request not confirmed");
 if(switching&&off)record(this,"Switch • signed out on "+ip);
 if(switching&&off)runOnUiThread(()->{if(visible)openWifi();});
 if(signed||off){try{if(off)cm.reportNetworkConnectivity(n,false);}catch(Exception ignored){}
 final boolean success=signed;runOnUiThread(()->{banner(success?"✓   Signed in":"!   Signed out",success?0xff004d3d:0xff942e18,success?0xffd6f3e9:0xffffe1d7);result.setText("MIET confirmed. Checking internet...");});}
 Thread.sleep(a==1?700:250);}
 
 try{Network wifi=n;java.util.concurrent.FutureTask<Boolean> probe=new java.util.concurrent.FutureTask<>(()->{HttpURLConnection test=open(wifi,"https://www.google.com/generate_204");try{return test.getResponseCode()==204;}finally{test.disconnect();}});new Thread(probe).start();if(probe.get(3,java.util.concurrent.TimeUnit.SECONDS))online=true;}catch(Exception ignored){}
 if(!online&&!off&&(signed||a==0&&prefs.getBoolean("active",false))){
 try{HttpURLConnection alt=open(n,"https://1.1.1.1/");alt.setRequestMethod("HEAD");alt.setConnectTimeout(1500);alt.setReadTimeout(1500);int r=alt.getResponseCode();direct=r>=200&&r<400;alt.disconnect();}catch(Exception ignored){}
 }
 if(online&&prefs.getBoolean("active",false)&&ip.equals(prefs.getString("ip",""))&&!prefs.getBoolean("verified",false)){
 record(this,"Internet verified");prefs.edit().putBoolean("verified",true).apply();}
 if(online||direct)try{NetworkCapabilities c=cm.getNetworkCapabilities(n);if(c!=null&&!c.hasCapability(16))cm.reportNetworkConnectivity(n,true);}catch(Exception ignored){}
 }catch(Exception e){android.util.Log.w("HostelWiFi","Action "+a+" failed: "+e.getClass().getSimpleName());msg=e instanceof IOException&&e.getMessage()!=null&&e.getMessage().startsWith("Connect to MIET")?e.getMessage():"Could not verify portal response. Check Wi-Fi and try again.";}
 String m=msg.replace("&#39;",Character.toString((char)39)).replace("&amp;","&");final String addr=ip;final boolean ok=online,yes=signed,no=off,reachable=direct;
 runOnUiThread(()->{if(no&&!prefs.contains("sealed")&&!switching){prefs.edit().remove("id").apply();user.setText("");}if(replacing&&no){forget();record(this,"Account removed");}
 if(yes)syncGuard(this);
 render(a,m,addr,ok,yes,no,reachable);
 if(replacing&&no){result.setText("Previous login removed. Enter the new roll number and password.");}
 if(saveAfter&&yes&&!prefs.contains("sealed"))result.append("\nPassword could not be saved. Sign in manually next time.");});}).start();}
}

