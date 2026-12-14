package com.amongusdetective.android;
import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.graphics.PixelFormat;
import android.hardware.display.*;
import android.media.*;
import android.media.projection.*;
import android.os.*;
import org.json.*;
import java.nio.ByteBuffer;

public class ScreenCaptureService extends Service {
 public static final String EXTRA_RESULT_CODE="resultCode", EXTRA_RESULT_DATA="resultData";
 public static final String ACTION_VISUAL_SCAN="com.amongusdetective.android.VISUAL_SCAN", EXTRA_SCAN="scan";
 private static final String CHANNEL="detective_capture";
 private MediaProjection projection; private VirtualDisplay display; private ImageReader reader;
 private HandlerThread scanThread; private Handler scanHandler; private long lastScan;
 @Override public int onStartCommand(Intent intent,int flags,int startId){
  if(intent==null||!intent.hasExtra(EXTRA_RESULT_DATA)){stopSelf();return START_NOT_STICKY;}
  createChannel();
  Notification n=new Notification.Builder(this,CHANNEL).setContentTitle("Among Us Detective").setContentText("Screen sharing and experimental colour sampling active. Stop in the app to end.").setSmallIcon(android.R.drawable.ic_menu_view).setOngoing(true).build();
  if(Build.VERSION.SDK_INT>=29)startForeground(7,n,ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION);else startForeground(7,n);
  try{
   int code=intent.getIntExtra(EXTRA_RESULT_CODE,0); Intent data=getIntentExtra(intent);
   MediaProjectionManager manager=(MediaProjectionManager)getSystemService(MEDIA_PROJECTION_SERVICE);
   projection=manager.getMediaProjection(code,data); if(projection==null){stopSelf();return START_NOT_STICKY;}
   projection.registerCallback(new MediaProjection.Callback(){@Override public void onStop(){stopSelf();}},null);
   android.util.DisplayMetrics m=getResources().getDisplayMetrics();
   reader=ImageReader.newInstance(m.widthPixels,m.heightPixels,PixelFormat.RGBA_8888,2);
   scanThread=new HandlerThread("DetectiveVisualScan");scanThread.start();scanHandler=new Handler(scanThread.getLooper());
   reader.setOnImageAvailableListener(source->{
    Image image=null;try{long now=System.currentTimeMillis();if(now-lastScan<1500){Image skip=source.acquireLatestImage();if(skip!=null)skip.close();return;}
     image=source.acquireLatestImage();if(image!=null){lastScan=now;publishPaletteScan(image);}
    }catch(Exception ignored){}finally{if(image!=null)image.close();}
   },scanHandler);
   display=projection.createVirtualDisplay("Among Us Detective",m.widthPixels,m.heightPixels,m.densityDpi,DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,reader.getSurface(),null,null);
  }catch(Exception e){stopSelf();} return START_NOT_STICKY;
 }
 // Experimental palette sampling only; no player, role, room or event recognition.
 private void publishPaletteScan(Image image){
  Image.Plane[] planes=image.getPlanes();if(planes.length==0)return;ByteBuffer b=planes[0].getBuffer();
  int w=image.getWidth(),h=image.getHeight(),row=planes[0].getRowStride(),pixel=planes[0].getPixelStride();
  String[] names={"Red","Blue","Green","Pink","Orange","Yellow","Black","White","Purple","Brown","Cyan","Lime","Maroon","Rose","Banana","Gray","Tan","Coral"};
  int[][] rgb={{210,45,55},{45,95,210},{55,155,65},{230,125,165},{225,125,35},{235,205,55},{40,45,55},{225,230,235},{125,65,180},{115,75,45},{45,190,205},{125,205,55},{115,30,45},{235,155,175},{235,220,125},{115,125,135},{185,145,105},{230,105,85}};
  int[] counts=new int[names.length];int sampled=0;
  for(int y=h/8;y<h*7/8;y+=10)for(int x=w/10;x<w*9/10;x+=10){
   int o=y*row+x*pixel;if(o+2>=b.limit())continue;
   int r=b.get(o)&255,g=b.get(o+1)&255,bl=b.get(o+2)&255;sampled++;
   int best=-1,distBest=Integer.MAX_VALUE;
   for(int i=0;i<rgb.length;i++){int dr=r-rgb[i][0],dg=g-rgb[i][1],db=bl-rgb[i][2],d=dr*dr+dg*dg+db*db;if(d<distBest){distBest=d;best=i;}}
   if(best>=0&&distBest<3600)counts[best]++;
  }
  try{JSONArray candidates=new JSONArray();for(int i=0;i<counts.length;i++)if(counts[i]>=18)candidates.put(new JSONObject().put("colour",names[i]).put("samples",counts[i]));
   JSONObject result=new JSONObject().put("sampledPixels",sampled).put("candidates",candidates).put("capturedAt",System.currentTimeMillis());
   Intent update=new Intent(ACTION_VISUAL_SCAN);update.setPackage(getPackageName());update.putExtra(EXTRA_SCAN,result.toString());sendBroadcast(update);
  }catch(Exception ignored){}
 }
 private Intent getIntentExtra(Intent s){if(Build.VERSION.SDK_INT>=33)return s.getParcelableExtra(EXTRA_RESULT_DATA,Intent.class);return s.getParcelableExtra(EXTRA_RESULT_DATA);}
 private void createChannel(){if(Build.VERSION.SDK_INT>=26){NotificationChannel c=new NotificationChannel(CHANNEL,"Screen sharing",NotificationManager.IMPORTANCE_LOW);((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(c);}}
 @Override public void onDestroy(){if(reader!=null){reader.setOnImageAvailableListener(null,null);reader.close();}if(display!=null)display.release();if(projection!=null)projection.stop();if(scanThread!=null)scanThread.quitSafely();projection=null;display=null;reader=null;scanThread=null;scanHandler=null;stopForeground(true);super.onDestroy();}
 @Override public IBinder onBind(Intent intent){return null;}
}