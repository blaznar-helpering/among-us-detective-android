package com.amongusdetective.android;

import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.graphics.Bitmap;
import android.graphics.PixelFormat;
import android.hardware.display.*;
import android.media.*;
import android.media.projection.*;
import android.os.*;
import org.json.*;
import java.nio.ByteBuffer;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

/** Local-only screen analysis. Object recognition requires a user-imported compatible custom model. */
public class ScreenCaptureService extends Service {
 public static final String EXTRA_RESULT_CODE="resultCode", EXTRA_RESULT_DATA="resultData";
 public static final String ACTION_VISUAL_SCAN="com.amongusdetective.android.VISUAL_SCAN", EXTRA_SCAN="scan";
 public static final String ACTION_VISUAL_DETECTIONS="com.amongusdetective.android.VISUAL_DETECTIONS", EXTRA_DETECTIONS="detections";
 public static final String ACTION_FRAME_READY="com.amongusdetective.android.FRAME_READY", EXTRA_FRAME_PATH="framePath";
 private static final String CHANNEL="detective_capture";
 private MediaProjection projection; private VirtualDisplay display; private ImageReader reader;
 private HandlerThread scanThread; private Handler scanHandler; private long lastScan,lastDetection,lastObjectDetection,lastFrameSave;
 private AmongUsVisionDetector visionDetector;
 private TextRecognizer textRecognizer;
 private boolean ocrBusy=false;
 @Override public int onStartCommand(Intent intent,int flags,int startId){
  if(intent==null||!intent.hasExtra(EXTRA_RESULT_DATA)){stopSelf();return START_NOT_STICKY;}
  createChannel();
  textRecognizer=TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
  String modelPath=getSharedPreferences("detective_vision",MODE_PRIVATE).getString("model_path",null);
  String notice=modelPath!=null?"AI object detector and local colour sampling active.":"Colour sampling active; import a trained vision model for object recognition.";
  Notification n=new Notification.Builder(this,CHANNEL).setContentTitle("Among Us Detective").setContentText(notice+" Stop in the app to end.").setSmallIcon(android.R.drawable.ic_menu_view).setOngoing(true).build();
  if(Build.VERSION.SDK_INT>=29)startForeground(7,n,ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION);else startForeground(7,n);
  try{
   if(modelPath!=null){try{visionDetector=new AmongUsVisionDetector(this,modelPath);}catch(Exception e){sendDetectionStatus("Vision model could not load: "+e.getMessage());}}
   else sendDetectionStatus("No vision model loaded. Import a trained Among Us .tflite detector first.");
   int code=intent.getIntExtra(EXTRA_RESULT_CODE,0);Intent data=getIntentExtra(intent);
   MediaProjectionManager manager=(MediaProjectionManager)getSystemService(MEDIA_PROJECTION_SERVICE);
   projection=manager.getMediaProjection(code,data);if(projection==null){stopSelf();return START_NOT_STICKY;}
   projection.registerCallback(new MediaProjection.Callback(){@Override public void onStop(){stopSelf();}},null);
   android.util.DisplayMetrics m=getResources().getDisplayMetrics();
   reader=ImageReader.newInstance(m.widthPixels,m.heightPixels,PixelFormat.RGBA_8888,2);
   scanThread=new HandlerThread("DetectiveVisualScan");scanThread.start();scanHandler=new Handler(scanThread.getLooper());
   reader.setOnImageAvailableListener(source->{
    Image image=null;try{long now=System.currentTimeMillis();image=source.acquireLatestImage();if(image==null)return;
     if(now-lastScan>=1500){lastScan=now;publishPaletteScan(image);}
     if(now-lastFrameSave>=3000){lastFrameSave=now;saveLatestFrame(image);}
     if(now-lastDetection>=1800){lastDetection=now;runVisibleLabelOCR(image);}
     if(visionDetector!=null&&now-lastObjectDetection>=2500){lastObjectDetection=now;runObjectDetection(image);}
    }catch(Exception ignored){}finally{if(image!=null)image.close();}
   },scanHandler);
   display=projection.createVirtualDisplay("Among Us Detective",m.widthPixels,m.heightPixels,m.densityDpi,DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,reader.getSurface(),null,null);
  }catch(Exception e){sendDetectionStatus("Screen analysis stopped: "+e.getMessage());stopSelf();}
  return START_NOT_STICKY;
 }
 private void saveLatestFrame(Image image){
  Bitmap full=null,scaled=null;
  try{
   Image.Plane[] planes=image.getPlanes();if(planes.length==0)return;
   ByteBuffer buffer=planes[0].getBuffer();int width=image.getWidth(),height=image.getHeight();
   int rowStride=planes[0].getRowStride(),pixelStride=planes[0].getPixelStride();
   int[] pixels=new int[width*height];
   for(int y=0;y<height;y++)for(int x=0;x<width;x++){
    int offset=y*rowStride+x*pixelStride;
    int red=buffer.get(offset)&255,green=buffer.get(offset+1)&255,blue=buffer.get(offset+2)&255,alpha=buffer.get(offset+3)&255;
    pixels[y*width+x]=(alpha<<24)|(red<<16)|(green<<8)|blue;
   }
   full=Bitmap.createBitmap(pixels,width,height,Bitmap.Config.ARGB_8888);
   int maxSide=768;float scale=Math.min(1f,maxSide/(float)Math.max(width,height));
   int outW=Math.max(1,Math.round(width*scale)),outH=Math.max(1,Math.round(height*scale));
   scaled=Bitmap.createScaledBitmap(full,outW,outH,true);
   long frameId=System.currentTimeMillis();
   java.io.File target=new java.io.File(getCacheDir(),"among-us-screen-"+frameId+".jpg");
   java.io.File temp=new java.io.File(getCacheDir(),"among-us-screen-"+frameId+".tmp");
   try(java.io.FileOutputStream stream=new java.io.FileOutputStream(temp)){
    scaled.compress(Bitmap.CompressFormat.JPEG,68,stream);stream.flush();stream.getFD().sync();
   }
   if(target.exists())target.delete();
   if(!temp.renameTo(target))throw new java.io.IOException("Could not update the latest screen frame.");
   java.io.File[] cached=getCacheDir().listFiles((dir,name)->name.startsWith("among-us-screen-")&&name.endsWith(".jpg"));
   if(cached!=null)for(java.io.File old:cached)if(frameId-old.lastModified()>600000L)old.delete();
   Intent update=new Intent(ACTION_FRAME_READY);update.setPackage(getPackageName());
   update.putExtra(EXTRA_FRAME_PATH,target.getAbsolutePath());sendBroadcast(update);
  }catch(Exception ignored){}
  finally{if(scaled!=null&&scaled!=full)scaled.recycle();if(full!=null)full.recycle();}
 }
 private void runVisibleLabelOCR(Image image){
  if(textRecognizer==null||ocrBusy)return;
  Bitmap bitmap=null;
  try{
   Image.Plane[] planes=image.getPlanes();if(planes.length==0)return;ByteBuffer buffer=planes[0].getBuffer();
   int width=image.getWidth(),height=image.getHeight(),rowStride=planes[0].getRowStride(),pixelStride=planes[0].getPixelStride();
   int[] pixels=new int[width*height];
   for(int y=0;y<height;y++)for(int x=0;x<width;x++){int o=y*rowStride+x*pixelStride;int r=buffer.get(o)&255,g=buffer.get(o+1)&255,b=buffer.get(o+2)&255,a=buffer.get(o+3)&255;pixels[y*width+x]=(a<<24)|(r<<16)|(g<<8)|b;}
   bitmap=Bitmap.createBitmap(pixels,width,height,Bitmap.Config.ARGB_8888);
   ocrBusy=true;
   Bitmap frame=bitmap;
   textRecognizer.process(InputImage.fromBitmap(frame,0))
    .addOnSuccessListener(result->{
     try{
      JSONArray labels=new JSONArray();
      for(com.google.mlkit.vision.text.Text.TextBlock block:result.getTextBlocks()){
       String raw=block.getText().trim();String normalized=raw.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z ]","");
       String[] words=normalized.split("\\s+");
       for(String word:words)if(isAmongUsColourLabel(word)){
        android.graphics.Rect box=block.getBoundingBox();if(box==null)continue;
        labels.put(new JSONObject().put("label",word).put("left",box.left/(double)frame.getWidth()).put("top",box.top/(double)frame.getHeight()).put("right",box.right/(double)frame.getWidth()).put("bottom",box.bottom/(double)frame.getHeight()).put("source","colourblind-text"));
       }
      }
      JSONObject payload=new JSONObject().put("labels",labels).put("capturedAt",System.currentTimeMillis()).put("source","on-device OCR");
      Intent update=new Intent(ACTION_VISUAL_DETECTIONS);update.setPackage(getPackageName());update.putExtra(EXTRA_DETECTIONS,payload.toString());sendBroadcast(update);
     }catch(Exception ignored){}finally{frame.recycle();ocrBusy=false;}
    }).addOnFailureListener(error->{frame.recycle();ocrBusy=false;});
   bitmap=null;
  }catch(Exception error){if(bitmap!=null)bitmap.recycle();ocrBusy=false;}
 }
 private boolean isAmongUsColourLabel(String word){
  switch(word){
   case "red":case "blue":case "green":case "pink":case "orange":case "yellow":
   case "black":case "white":case "purple":case "brown":case "cyan":case "lime":
   case "maroon":case "rose":case "banana":case "gray":case "grey":case "tan":case "coral":return true;
   default:return false;
  }
 }
 private void runObjectDetection(Image image){
  Bitmap bitmap=null;
  try{
   Image.Plane[] planes=image.getPlanes();if(planes.length==0)return;ByteBuffer buffer=planes[0].getBuffer();
   int width=image.getWidth(),height=image.getHeight(),rowStride=planes[0].getRowStride(),pixelStride=planes[0].getPixelStride();
   int[] pixels=new int[width*height];
   for(int y=0;y<height;y++)for(int x=0;x<width;x++){int o=y*rowStride+x*pixelStride;int r=buffer.get(o)&255,g=buffer.get(o+1)&255,b=buffer.get(o+2)&255,a=buffer.get(o+3)&255;pixels[y*width+x]=(a<<24)|(r<<16)|(g<<8)|b;}
   bitmap=Bitmap.createBitmap(pixels,width,height,Bitmap.Config.ARGB_8888);
   JSONArray found=visionDetector.detect(bitmap);
   JSONObject result=new JSONObject().put("detections",found).put("width",width).put("height",height).put("capturedAt",System.currentTimeMillis()).put("modelBacked",true);
   Intent update=new Intent(ACTION_VISUAL_DETECTIONS);update.setPackage(getPackageName());update.putExtra(EXTRA_DETECTIONS,result.toString());sendBroadcast(update);
  }catch(Exception e){sendDetectionStatus("Vision inference issue: "+e.getMessage());}
  finally{if(bitmap!=null)bitmap.recycle();}
 }
 private void sendDetectionStatus(String status){
  try{JSONObject result=new JSONObject().put("status",status).put("detections",new JSONArray()).put("modelBacked",false);Intent update=new Intent(ACTION_VISUAL_DETECTIONS);update.setPackage(getPackageName());update.putExtra(EXTRA_DETECTIONS,result.toString());sendBroadcast(update);}catch(Exception ignored){}
 }
 private void publishPaletteScan(Image image){
  Image.Plane[] planes=image.getPlanes();if(planes.length==0)return;ByteBuffer b=planes[0].getBuffer();
  int w=image.getWidth(),h=image.getHeight(),row=planes[0].getRowStride(),pixel=planes[0].getPixelStride();
  String[] names={"Red","Blue","Green","Pink","Orange","Yellow","Black","White","Purple","Brown","Cyan","Lime","Maroon","Rose","Banana","Gray","Tan","Coral"};
  int[][] rgb={{210,45,55},{45,95,210},{55,155,65},{230,125,165},{225,125,35},{235,205,55},{40,45,55},{225,230,235},{125,65,180},{115,75,45},{45,190,205},{125,205,55},{115,30,45},{235,155,175},{235,220,125},{115,125,135},{185,145,105},{230,105,85}};
  int[] counts=new int[names.length];int sampled=0;
  for(int y=h/8;y<h*7/8;y+=10)for(int x=w/10;x<w*9/10;x+=10){int o=y*row+x*pixel;if(o+2>=b.limit())continue;int r=b.get(o)&255,g=b.get(o+1)&255,bl=b.get(o+2)&255;sampled++;int best=-1,distBest=Integer.MAX_VALUE;for(int i=0;i<rgb.length;i++){int dr=r-rgb[i][0],dg=g-rgb[i][1],db=bl-rgb[i][2],d=dr*dr+dg*dg+db*db;if(d<distBest){distBest=d;best=i;}}if(best>=0&&distBest<3600)counts[best]++;}
  try{JSONArray candidates=new JSONArray();for(int i=0;i<counts.length;i++)if(counts[i]>=18)candidates.put(new JSONObject().put("colour",names[i]).put("samples",counts[i]));JSONObject result=new JSONObject().put("sampledPixels",sampled).put("candidates",candidates).put("capturedAt",System.currentTimeMillis());Intent update=new Intent(ACTION_VISUAL_SCAN);update.setPackage(getPackageName());update.putExtra(EXTRA_SCAN,result.toString());sendBroadcast(update);}catch(Exception ignored){}
 }
 private Intent getIntentExtra(Intent s){if(Build.VERSION.SDK_INT>=33)return s.getParcelableExtra(EXTRA_RESULT_DATA,Intent.class);return s.getParcelableExtra(EXTRA_RESULT_DATA);}
 private void createChannel(){if(Build.VERSION.SDK_INT>=26){NotificationChannel c=new NotificationChannel(CHANNEL,"Screen sharing",NotificationManager.IMPORTANCE_LOW);((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(c);}}
 @Override public void onDestroy(){if(reader!=null){reader.setOnImageAvailableListener(null,null);reader.close();}if(display!=null)display.release();if(projection!=null)projection.stop();if(scanThread!=null)scanThread.quitSafely();if(visionDetector!=null)visionDetector.close();if(textRecognizer!=null)textRecognizer.close();projection=null;display=null;reader=null;scanThread=null;scanHandler=null;visionDetector=null;stopForeground(true);super.onDestroy();}
 @Override public IBinder onBind(Intent intent){return null;}
}