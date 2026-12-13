package com.amongusdetective.android;

import android.app.Service;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.content.Context;
import org.json.JSONArray;
import org.json.JSONObject;

public class BubbleService extends Service {
    private WindowManager manager;
    private TextView bubble;
    private WindowManager.LayoutParams bubbleParams;
    private View panel;
    private WindowManager.LayoutParams panelParams;
    private float downRawX, downRawY;
    private int startX, startY;
    private boolean moved;
    private float panelDownRawX, panelDownRawY;
    private int panelStartX, panelStartY;

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Allow display over other apps first.", Toast.LENGTH_SHORT).show();
            stopSelf(); return START_NOT_STICKY;
        }
        if (bubble != null) return START_STICKY;
        manager = (WindowManager)getSystemService(WINDOW_SERVICE);
        bubble = new TextView(this);
        bubble.setText("🔎"); bubble.setTextSize(25); bubble.setTextColor(0xFF07141B);
        bubble.setGravity(Gravity.CENTER);
        GradientDrawable bg = new GradientDrawable(); bg.setColor(0xFF65D8D5);
        bg.setCornerRadius(1000); bg.setStroke(3, 0xFFFFFFFF);
        bubble.setBackground(bg); bubble.setElevation(14);
        bubble.setOnLongClickListener(v -> { stopSelf(); return true; });
        int type = Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY : WindowManager.LayoutParams.TYPE_PHONE;
        bubbleParams = new WindowManager.LayoutParams(dp(58), dp(58), type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT);
        bubbleParams.gravity = Gravity.TOP | Gravity.START; bubbleParams.x = dp(18); bubbleParams.y = dp(220);
        bubble.setOnTouchListener((view, event) -> {
            switch(event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    downRawX=event.getRawX(); downRawY=event.getRawY(); startX=bubbleParams.x; startY=bubbleParams.y; moved=false; return true;
                case MotionEvent.ACTION_MOVE:
                    int dx=(int)(event.getRawX()-downRawX), dy=(int)(event.getRawY()-downRawY);
                    if(Math.abs(dx)>8 || Math.abs(dy)>8) moved=true;
                    if(moved){bubbleParams.x=Math.max(0,startX+dx);bubbleParams.y=Math.max(0,startY+dy);try{manager.updateViewLayout(bubble,bubbleParams);}catch(Exception ignored){}}
                    return true;
                case MotionEvent.ACTION_UP: if(!moved) togglePanel(); return true;
                case MotionEvent.ACTION_CANCEL: return true;
            }
            return true;
        });
        try { manager.addView(bubble,bubbleParams); }
        catch(Exception e){bubble=null;Toast.makeText(this,"Couldn't display detective bubble.",Toast.LENGTH_SHORT).show();stopSelf();}
        return START_STICKY;
    }

    private int dp(float value){return (int)(value*getResources().getDisplayMetrics().density+0.5f);}
    private GradientDrawable shape(int color,int stroke){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(12));d.setStroke(dp(1),stroke);return d;}
    private TextView text(String value,int size,int color){TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(color);t.setPadding(dp(10),dp(8),dp(10),dp(8));return t;}
    private Button button(String value,Runnable action){Button b=new Button(this);b.setText(value);b.setTextSize(13);b.setAllCaps(false);b.setTextColor(0xFFEAF4FA);b.setPadding(dp(12),dp(9),dp(12),dp(9));b.setMinHeight(dp(44));b.setBackground(shape(0xFF1A3042,0xFF365064));b.setOnClickListener(v->action.run());return b;}
    private LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);l.setPadding(dp(14),dp(12),dp(14),dp(14));l.setBackground(shape(0xFF101E2C,0xFF294052));l.setElevation(dp(12));return l;}
    private void togglePanel(){if(panel!=null){removePanel();return;}showMenu();}
    private void attachPanel(View view,int width){
        LinearLayout frame=new LinearLayout(this);
        frame.setOrientation(LinearLayout.VERTICAL);
        frame.setBackground(shape(0xFF101E2C,0xFF294052));

        // A dedicated drag strip keeps scrolling and form controls usable.
        TextView dragHandle=text("⠿   DRAG HUD TO MOVE",11,0xFF65D8D5);
        dragHandle.setGravity(Gravity.CENTER);
        dragHandle.setPadding(dp(12),dp(10),dp(12),dp(10));
        dragHandle.setBackground(shape(0xFF172B3B,0xFF365064));
        dragHandle.setContentDescription("Drag to move the detective HUD");
        dragHandle.setOnTouchListener((v,event)->{
            switch(event.getAction()){
                case MotionEvent.ACTION_DOWN:
                    panelDownRawX=event.getRawX();panelDownRawY=event.getRawY();
                    panelStartX=panelParams.x;panelStartY=panelParams.y;
                    return true;
                case MotionEvent.ACTION_MOVE:
                    int dx=(int)(event.getRawX()-panelDownRawX);
                    int dy=(int)(event.getRawY()-panelDownRawY);
                    int screenW=getResources().getDisplayMetrics().widthPixels;
                    int screenH=getResources().getDisplayMetrics().heightPixels;
                    int maxX=Math.max(0,screenW-panelParams.width);
                    int maxY=Math.max(dp(8),screenH-panelParams.height-dp(120));
                    panelParams.x=Math.max(0,Math.min(maxX,panelStartX+dx));
                    panelParams.y=Math.max(dp(8),Math.min(maxY,panelStartY+dy));
                    try{manager.updateViewLayout(panel,panelParams);}catch(Exception ignored){}
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    return true;
            }
            return true;
        });
        frame.addView(dragHandle,new LinearLayout.LayoutParams(-1,-2));

        ScrollView scroller=new ScrollView(this);
        scroller.setFillViewport(true);
        scroller.setVerticalScrollBarEnabled(true);
        scroller.addView(view);
        frame.addView(scroller,new LinearLayout.LayoutParams(-1,0,1f));
        panel=frame;

        int type=Build.VERSION.SDK_INT>=26?WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY:WindowManager.LayoutParams.TYPE_PHONE;
        int screenW=getResources().getDisplayMetrics().widthPixels;
        int screenH=getResources().getDisplayMetrics().heightPixels;
        int panelWidth=Math.min(dp(width),Math.max(dp(240),screenW-dp(24)));
        int maxHeight=Math.min((int)(screenH*0.66f),screenH-dp(150));
        panelParams=new WindowManager.LayoutParams(panelWidth,maxHeight,type,
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT);
        // TOP|START makes drag coordinates predictable; the bottom is kept clear for system navigation.
        panelParams.gravity=Gravity.TOP|Gravity.START;panelParams.x=dp(12);panelParams.y=dp(48);
        try{manager.addView(panel,panelParams);}catch(Exception e){panel=null;Toast.makeText(this,"Couldn't open detective menu.",Toast.LENGTH_SHORT).show();}
    }
    private void removePanel(){if(panel!=null){try{manager.removeView(panel);}catch(Exception ignored){}panel=null;}}
    private void showMenu(){
        LinearLayout box=column();
        TextView eyebrow=text("FAIR-PLAY FIELD INVESTIGATION UNIT",10,0xFF65D8D5);
        eyebrow.setLetterSpacing(0.08f);box.addView(eyebrow);
        TextView title=text("AMONG US\nDETECTIVE.",22,0xFFEDF4FA);
        title.setTypeface(android.graphics.Typeface.DEFAULT,android.graphics.Typeface.BOLD);
        title.setPadding(dp(8),dp(5),dp(8),dp(4));box.addView(title);
        TextView subtitle=text("QUICK INVESTIGATION HUD",10,0xFF9FB1C0);box.addView(subtitle);
        box.addView(button("✕   CLOSE MENU",this::removePanel));
        Button stop=button("STOP OVERLAY COMPLETELY",this::stopSelf);
        stop.setTextColor(0xFFFFE3E5);stop.setBackground(shape(0xFF4B2730,0xFFB65B67));box.addView(stop);
        TextView tools=text("QUICK TOOLS",10,0xFF65D8D5);tools.setPadding(dp(8),dp(12),dp(8),dp(4));box.addView(tools);
        box.addView(button("👥   Registered players",()->showPlayers()));
        box.addView(button("📍   Record a sighting",()->showSightingForm()));
        box.addView(button("🚨   Report an event",()->showEventForm()));
        box.addView(button("🗂   Evidence log status",()->showEvidenceStatus()));
        TextView foot=text("Case notes sync to the main app when it is open.",10,0xFF9FB1C0);box.addView(foot);
        attachPanel(box,320);
    }
    private void showPlayers(){
        JSONArray roster=getPrefs().optJSONArray("roster");
        StringBuilder s=new StringBuilder("REGISTERED PLAYERS\n");
        if(roster==null||roster.length()==0)s.append("No roster synced yet. Open the app and start a match first.");
        else for(int i=0;i<roster.length();i++)s.append("• ").append(roster.optString(i)).append("\n");
        LinearLayout box=column();box.addView(text(s.toString(),14,0xFFFFFFFF));
        box.addView(button("← Back",()->{removePanel();showMenu();}));attachPanel(box,270);
    }
    private void showSightingForm(){
        LinearLayout box=column();box.addView(text("RECORD SIGHTING",16,0xFF65D8D5));
        EditText player=field("Player colour (e.g. Cyan)"),room=field("Room / location"),seconds=field("Seconds since round start"),note=field("What did you observe? (optional)");
        seconds.setInputType(2);box.addView(player);box.addView(room);box.addView(seconds);box.addView(note);
        box.addView(button("Save sighting",()->{
            if(player.getText().toString().trim().isEmpty()||room.getText().toString().trim().isEmpty()){Toast.makeText(this,"Enter a player and room.",Toast.LENGTH_SHORT).show();return;}
            JSONObject entry=new JSONObject();try{entry.put("id",System.currentTimeMillis());entry.put("type","Sighting");entry.put("player",player.getText().toString().trim());entry.put("location",room.getText().toString().trim());entry.put("seconds",Integer.parseInt(seconds.getText().toString().trim().isEmpty()?"0":seconds.getText().toString().trim()));entry.put("note",note.getText().toString().trim());entry.put("confidence","medium");entry.put("at",java.time.Instant.now().toString());appendQuick(entry);}catch(Exception e){Toast.makeText(this,"Couldn't save that entry.",Toast.LENGTH_SHORT).show();return;}
            Toast.makeText(this,"Sighting queued for the main evidence timeline.",Toast.LENGTH_LONG).show();removePanel();
        }));
        box.addView(button("← Back",()->{removePanel();showMenu();}));attachPanel(box,290);
    }
    private void showEventForm(){
        LinearLayout box=column();box.addView(text("REPORT AN EVENT",16,0xFF65D8D5));
        EditText typeField=field("Event type (meeting / body / Noisemaker)"),player=field("Player (optional)"),room=field("Room (optional)"),seconds=field("Seconds since round start"),note=field("Details");
        seconds.setInputType(2);box.addView(typeField);box.addView(player);box.addView(room);box.addView(seconds);box.addView(note);
        box.addView(button("Save event",()->{JSONObject entry=new JSONObject();try{entry.put("id",System.currentTimeMillis());entry.put("type",typeField.getText().toString().trim().isEmpty()?"Other observation":typeField.getText().toString().trim());entry.put("player",player.getText().toString().trim());entry.put("location",room.getText().toString().trim());entry.put("seconds",Integer.parseInt(seconds.getText().toString().trim().isEmpty()?"0":seconds.getText().toString().trim()));entry.put("note",note.getText().toString().trim());entry.put("confidence","user-reported");entry.put("at",java.time.Instant.now().toString());appendQuick(entry);}catch(Exception e){Toast.makeText(this,"Couldn't save event.",Toast.LENGTH_SHORT).show();return;}Toast.makeText(this,"Event queued for the main evidence timeline.",Toast.LENGTH_LONG).show();removePanel();}));
        box.addView(button("← Back",()->{removePanel();showMenu();}));attachPanel(box,290);
    }
    private EditText field(String hint){EditText e=new EditText(this);e.setSingleLine(false);e.setTextSize(14);e.setHint(hint);e.setHintTextColor(0xFF9FB1C0);e.setTextColor(0xFFFFFFFF);e.setPadding(dp(10),dp(7),dp(10),dp(7));return e;}
    private JSONObject getPrefs(){try{return new JSONObject(getSharedPreferences("detective_overlay",MODE_PRIVATE).getString("state","{}"));}catch(Exception e){return new JSONObject();}}
    private void appendQuick(JSONObject entry){try{JSONArray list=new JSONArray(getSharedPreferences("detective_overlay",MODE_PRIVATE).getString("quick_entries","[]"));list.put(entry);getSharedPreferences("detective_overlay",MODE_PRIVATE).edit().putString("quick_entries",list.toString()).apply();}catch(Exception ignored){}}
    private void showEvidenceStatus(){try{JSONArray list=new JSONArray(getSharedPreferences("detective_overlay",MODE_PRIVATE).getString("quick_entries","[]"));Toast.makeText(this,list.length()+" overlay entries waiting to sync when the main app opens.",Toast.LENGTH_LONG).show();}catch(Exception e){Toast.makeText(this,"No queued entries.",Toast.LENGTH_SHORT).show();}}
    @Override public void onDestroy(){removePanel();if(bubble!=null&&manager!=null){try{manager.removeView(bubble);}catch(Exception ignored){}}bubble=null;super.onDestroy();}
    @Override public IBinder onBind(Intent intent){return null;}
}