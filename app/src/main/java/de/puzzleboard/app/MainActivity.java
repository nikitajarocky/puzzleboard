package de.puzzleboard.app;

import android.app.*;
import android.content.*;
import android.database.Cursor;
import android.graphics.*;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.*;
import android.provider.OpenableColumns;
import android.view.*;
import android.util.AtomicFile;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.net.*;
import java.util.*;

public class MainActivity extends Activity {
    static final String[] TITLES={"Car Repair","The Backyard Garden","Netflix and Kill","A Walk in the Park","The Art School","Preppers","The Courtroom","The Golf Course","The Zoo","The Botanical Garden","The Mystery Islands","Holiday Shopping"};
    static final String[] SLUGS={"car-repair","the-backyard-garden","netflix-and-kill","a-walk-in-the-park","the-art-school","preppers","the-courtroom","the-golf-course","the-zoo","the-botanical-garden","the-mystery-islands","holiday-shopping"};
    static final String[] LEVELS={"6×6 · sehr leicht","9×9 · leicht","6×6 · leicht","9×9 · leicht","9×9 · mittel","9×9 · mittel","9×9 · leicht","16×16 · Experte","16×16 · Experte","12×12 · schwer","16×16 · Experte","11×11 · mittel"};
    static final String BASE="https://murdoku.com/pdf/";
    static final int BG=0xff121c26, PANEL=0xff253546, FG=0xffeff5ff;
    File dir, current; LinearLayout root; Board board; PdfRenderer renderer; int page=0, generation=0; String title=""; TextView pageLabel; Button stampButton; Button[] toolButtons;
    int ink=0xff155bd2, tool=1; float size=1f; String stamp="A"; boolean busy=false;
    @Override public void onCreate(Bundle b){super.onCreate(b); dir=new File(getFilesDir(),"puzzles");dir.mkdirs();library();}
    int dp(float d){return (int)(d*getResources().getDisplayMetrics().density+.5f);}
    LinearLayout vertical(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
    void start(){root=vertical();root.setBackgroundColor(BG);setContentView(root);}
    TextView label(String t,int sp){TextView v=new TextView(this);v.setText(t);v.setTextSize(sp);v.setTextColor(FG);v.setPadding(dp(12),dp(8),dp(12),dp(8));return v;}
    Button button(String t,Runnable r){Button b=new Button(this);b.setText(t);b.setAllCaps(false);b.setTextSize(13);b.setOnClickListener(v->r.run());return b;}
    void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
    LinearLayout bar(){HorizontalScrollView s=new HorizontalScrollView(this);s.setHorizontalScrollBarEnabled(false);LinearLayout l=new LinearLayout(this);s.addView(l);root.addView(s);return l;}
    void closeDoc(){if(board!=null){board.save();board.dispose();board=null;}if(renderer!=null){renderer.close();renderer=null;}}
    void library(){generation++;closeDoc();start();root.addView(label("Puzzle Board  ·  Rätselbibliothek",23));root.addView(label("Originalfälle von murdoku.com · lokal bearbeiten",14));LinearLayout top=bar();top.addView(button("PDF importieren",()->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("application/pdf");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,10);}));top.addView(button("Originalseite",()->startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://murdoku.com/de/print")))));
        ScrollView scroll=new ScrollView(this);LinearLayout list=vertical();scroll.addView(list);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        for(int i=0;i<TITLES.length;i++){final int j=i;File f=new File(dir,SLUGS[i]+"-color.pdf");File bw=new File(dir,SLUGS[i]+"-bw.pdf");String status=(new File(dir,f.getName()+".0.json").length()>2||new File(dir,bw.getName()+".0.json").length()>2)?" · bearbeitet":(f.exists()||bw.exists())?" · offline":"";TextView v=label(TITLES[i]+"\n"+LEVELS[i]+status,17);v.setBackgroundColor(PANEL);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(dp(10),dp(4),dp(10),dp(4));list.addView(v,lp);v.setOnClickListener(w->choose(j));}
        File[] files=dir.listFiles((d,n)->n.startsWith("import-")&&n.endsWith(".pdf"));if(files!=null)for(File f:files){TextView v=label(f.getName().substring(7),17);list.addView(v);v.setOnClickListener(w->open(f,f.getName().substring(7)));}
        list.addView(label("Inoffizieller Editor. Rätsel und Illustrationen: Manuel Garand und jeweilige Rechteinhaber. Keine Rätsel sind in der App enthalten.",12));
    }
    void choose(int i){String[] choices={"Farbe öffnen / laden","Schwarzweiß öffnen / laden","Lösung im Browser (Spoiler)"};new AlertDialog.Builder(this).setTitle(TITLES[i]).setItems(choices,(d,k)->{if(k==2){new AlertDialog.Builder(this).setMessage("Original-Lösung wirklich öffnen?").setNegativeButton("Abbrechen",null).setPositiveButton("Öffnen",(a,b)->startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(BASE+SLUGS[i]+"-solution.pdf")))).show();}else{String n=SLUGS[i]+(k==0?"-color.pdf":"-bw.pdf");File f=new File(dir,n);if(f.exists())open(f,TITLES[i]);else transfer(f,TITLES[i],()->{URLConnection c=new URL(BASE+n).openConnection();c.setConnectTimeout(15000);c.setReadTimeout(30000);return c.getInputStream();});}}).show();}
    interface StreamOp {InputStream get() throws Exception;}
    void transfer(File dest,String name,StreamOp src){if(busy)return;busy=true;int token=generation;ProgressDialog p=new ProgressDialog(this);p.setMessage("PDF wird geladen …");p.setCancelable(false);p.show();new Thread(()->{File temp=new File(dir,dest.getName()+".part");String error=null;try(InputStream in=src.get();OutputStream out=new FileOutputStream(temp)){if(in==null)throw new IOException("Keine Datei");byte[] b=new byte[32768];long total=0;int n;while((n=in.read(b))!=-1){total+=n;if(total>80L*1024*1024)throw new IOException("PDF größer als 80 MB");out.write(b,0,n);}}catch(Exception e){error=e.getMessage();if(error==null)error=e.toString();}if(error==null){try(ParcelFileDescriptor fd=ParcelFileDescriptor.open(temp,ParcelFileDescriptor.MODE_READ_ONLY)){PdfRenderer r=new PdfRenderer(fd);try{if(r.getPageCount()<1)throw new IOException("PDF ohne Seiten");}finally{r.close();}}catch(Exception e){error="Keine lesbare PDF-Datei: "+e.getMessage();}}if(error==null&&!temp.renameTo(dest))error="Speichern fehlgeschlagen";temp.delete();final String result=error;runOnUiThread(()->{busy=false;p.dismiss();if(isFinishing()||generation!=token)return;if(result!=null)toast(result);else open(dest,name);});}).start();}
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request!=10||result!=RESULT_OK||data==null||data.getData()==null)return;Uri uri=data.getData();String n="Rätsel.pdf";try(Cursor c=getContentResolver().query(uri,null,null,null,null)){if(c!=null&&c.moveToFirst()){int idx=c.getColumnIndex(OpenableColumns.DISPLAY_NAME);if(idx>=0)n=c.getString(idx);}}catch(Exception ignored){}if(n==null)n="Rätsel.pdf";n=n.replaceAll("[^\\p{L}\\p{N}._ -]","_");if(!n.toLowerCase(Locale.ROOT).endsWith(".pdf"))n+=".pdf";File f=new File(dir,"import-"+n);if(f.exists())f=new File(dir,"import-"+System.currentTimeMillis()+"-"+n);transfer(f,n,()->getContentResolver().openInputStream(uri));}
    void open(File f,String t){generation++;closeDoc();current=f;title=t;page=0;try{renderer=new PdfRenderer(ParcelFileDescriptor.open(f,ParcelFileDescriptor.MODE_READ_ONLY));editor();}catch(Exception e){toast("PDF kann nicht geöffnet werden: "+e.getMessage());library();}}
    void editor(){start();LinearLayout nav=bar();nav.addView(button("‹ Bibliothek",()->library()));nav.addView(button("− Seite",()->changePage(-1)));pageLabel=label(title+" · "+(page+1)+"/"+renderer.getPageCount(),15);nav.addView(pageLabel);nav.addView(button("Seite +",()->changePage(1)));nav.addView(button("Ansicht zurück",()->board.fit()));
        LinearLayout tools=bar();String[] labels={"Hand","Text","✕","✓","Stift","Marker","Radierer"};toolButtons=new Button[labels.length];for(int i=0;i<labels.length;i++){final int k=i;Button b=button(labels[i],()->{tool=k;refreshTools();});toolButtons[i]=b;tools.addView(b);}stampButton=button("Text: "+stamp,()->editStamp());tools.addView(stampButton);refreshTools();tools.addView(button("Farbe",()->pickColor()));tools.addView(button("Größe",()->pickSize()));tools.addView(button("↶",()->board.undo()));tools.addView(button("↷",()->board.redo()));tools.addView(button("Notiz",()->notes()));tools.addView(button("Alle löschen",()->new AlertDialog.Builder(this).setMessage("Markierungen dieser Seite löschen?").setNegativeButton("Nein",null).setPositiveButton("Löschen",(a,b)->board.clear()).show()));
        board=new Board();root.addView(board,new LinearLayout.LayoutParams(-1,0,1));board.load();root.addView(label("1 Finger: markieren · 2 Finger: zoomen/verschieben · Hand: verschieben",12));}
    void changePage(int d){int next=page+d;if(next<0||next>=renderer.getPageCount())return;board.save();board.dispose();page=next;editor();}
    void refreshTools(){if(toolButtons!=null)for(int i=0;i<toolButtons.length;i++)toolButtons[i].setTextColor(i==tool?0xff80dfff:FG);if(stampButton!=null)stampButton.setText("Text: "+stamp);}
    void editStamp(){EditText input=new EditText(this);input.setSingleLine(true);input.setText(stamp);new AlertDialog.Builder(this).setTitle("Text / Initialen").setView(input).setNegativeButton("Abbrechen",null).setPositiveButton("Übernehmen",(d,w)->{stamp=input.getText().toString().trim();if(stamp.length()==0)stamp="A";if(stamp.length()>40)stamp=stamp.substring(0,40);tool=1;refreshTools();}).show();}
    void pickColor(){String[] names={"Blau","Rot","Grün","Schwarz","Orange","Violett"};int[] colors={0xff155bd2,0xffd52c34,0xff16813c,0xff101010,0xfff1a414,0xff8736b3};new AlertDialog.Builder(this).setTitle("Farbe").setItems(names,(d,i)->{ink=colors[i];toast(names[i]);}).show();}
    void pickSize(){new AlertDialog.Builder(this).setTitle("Markierungsgröße").setItems(new String[]{"Klein","Mittel","Groß"},(d,i)->size=new float[]{.65f,1f,1.6f}[i]).show();}
    void notes(){String key="note:"+current.getName();EditText e=new EditText(this);e.setMinLines(4);e.setText(getPreferences(0).getString(key,""));new AlertDialog.Builder(this).setTitle("Fallnotizen").setView(e).setNegativeButton("Abbrechen",null).setPositiveButton("Speichern",(d,w)->getPreferences(0).edit().putString(key,e.getText().toString()).apply()).show();}
    @Override public void onBackPressed(){if(board!=null)library();else super.onBackPressed();}
    @Override protected void onPause(){if(board!=null)board.save();super.onPause();}
    @Override protected void onDestroy(){closeDoc();super.onDestroy();}

    class Board extends View {
        Bitmap bmp; float bw,bh,zoom=1,tx,ty; boolean ready=false,multi=false,drag=false; float downX,downY,lastX,lastY,dist,midX,midY; JSONObject pending; ArrayList<JSONObject> marks=new ArrayList<>(); ArrayDeque<String> undo=new ArrayDeque<>(),redo=new ArrayDeque<>(); Paint paint=new Paint(3); File store;
        Board(){super(MainActivity.this);setBackgroundColor(0xff0a121a);setLayerType(View.LAYER_TYPE_SOFTWARE,null);}
        void load(){store=new File(dir,current.getName()+"."+page+".json");try(PdfRenderer.Page pg=renderer.openPage(page)){float factor=Math.min(5f,3600f/Math.max(pg.getWidth(),pg.getHeight()));int w=Math.max(1,Math.round(pg.getWidth()*factor)),h=Math.max(1,Math.round(pg.getHeight()*factor));bmp=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);bmp.eraseColor(Color.WHITE);pg.render(bmp,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);bw=w;bh=h;restore(store.exists()?read(store):"[]");}catch(Exception e){toast("Seite konnte nicht dargestellt werden: "+e.getMessage());}requestLayout();invalidate();}
        String read(File f)throws Exception{try(InputStream in=new FileInputStream(f);ByteArrayOutputStream o=new ByteArrayOutputStream()){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1)o.write(b,0,n);return o.toString("UTF-8");}}
        String snapshot(){JSONArray a=new JSONArray();for(JSONObject m:marks)a.put(m);return a.toString();}
        void restore(String s){try{JSONArray a=new JSONArray(s);ArrayList<JSONObject> m=new ArrayList<>();for(int i=0;i<a.length();i++)m.add(a.getJSONObject(i));marks=m;}catch(Exception ignored){}invalidate();}
        void save(){if(store==null||bmp==null)return;AtomicFile af=new AtomicFile(store);FileOutputStream o=null;try{o=af.startWrite();o.write(snapshot().getBytes(java.nio.charset.StandardCharsets.UTF_8));af.finishWrite(o);}catch(Exception e){if(o!=null)af.failWrite(o);toast("Markierungen konnten nicht gespeichert werden");}}
        void checkpoint(){undo.push(snapshot());while(undo.size()>60)undo.removeLast();redo.clear();}
        void undo(){if(!undo.isEmpty()){redo.push(snapshot());restore(undo.pop());save();}}
        void redo(){if(!redo.isEmpty()){undo.push(snapshot());restore(redo.pop());save();}}
        void clear(){checkpoint();marks.clear();save();invalidate();}
        void dispose(){if(bmp!=null){bmp.recycle();bmp=null;}}
        float base(){return Math.min(getWidth()/bw,getHeight()/bh);}
        float scale(){return base()*zoom;}
        void fit(){if(bmp==null||getWidth()==0)return;zoom=1;tx=(getWidth()-bw*base())/2;ty=(getHeight()-bh*base())/2;ready=true;invalidate();}
        @Override protected void onSizeChanged(int w,int h,int ow,int oh){fit();}
        @Override protected void onDraw(Canvas c){super.onDraw(c);if(bmp==null)return;if(!ready)fit();c.save();c.translate(tx,ty);c.scale(scale(),scale());c.clipRect(0,0,bw,bh);paint.setAlpha(255);paint.setStyle(Paint.Style.FILL);c.drawBitmap(bmp,0,0,paint);for(JSONObject m:marks)drawMark(c,m);if(pending!=null)drawMark(c,pending);c.restore();}
        void drawMark(Canvas c,JSONObject m){int k=m.optInt("k");float x=(float)m.optDouble("x")*bw,y=(float)m.optDouble("y")*bh,r=(float)m.optDouble("r",.009)*bw;paint.setColor(m.optInt("c",ink));paint.setStrokeWidth(Math.max(2,r*.20f));paint.setStrokeCap(Paint.Cap.ROUND);paint.setStrokeJoin(Paint.Join.ROUND);paint.setStyle(Paint.Style.STROKE);if(k==1){paint.setStyle(Paint.Style.FILL);paint.setTextSize(r*2.15f);paint.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));paint.setTextAlign(Paint.Align.CENTER);float yy=y-(paint.ascent()+paint.descent())/2;int col=paint.getColor();paint.setStyle(Paint.Style.STROKE);paint.setColor(Color.WHITE);paint.setStrokeWidth(r*.20f);c.drawText(m.optString("s"),x,yy,paint);paint.setColor(col);paint.setStyle(Paint.Style.FILL);c.drawText(m.optString("s"),x,yy,paint);}else if(k==2){c.drawLine(x-r,y-r,x+r,y+r,paint);c.drawLine(x-r,y+r,x+r,y-r,paint);}else if(k==3){Path p=new Path();p.moveTo(x-r,y);p.lineTo(x-r*.25f,y+r*.7f);p.lineTo(x+r,y-r);c.drawPath(p,paint);}else if(k==4||k==5){if(k==5){paint.setAlpha(85);paint.setStrokeWidth(r*1.5f);}else paint.setStrokeWidth(r*.23f);JSONArray a=m.optJSONArray("p");if(a!=null&&a.length()>=2){Path p=new Path();p.moveTo((float)a.optDouble(0)*bw,(float)a.optDouble(1)*bh);for(int i=2;i+1<a.length();i+=2)p.lineTo((float)a.optDouble(i)*bw,(float)a.optDouble(i+1)*bh);if(a.length()==2)c.drawPoint((float)a.optDouble(0)*bw,(float)a.optDouble(1)*bh,paint);else c.drawPath(p,paint);}}paint.setAlpha(255);}
        float nx(float x){return (x-tx)/scale()/bw;}float ny(float y){return (y-ty)/scale()/bh;}
        boolean inside(float x,float y){return x>=0&&x<=1&&y>=0&&y<=1;}
        JSONObject mark(float x,float y){JSONObject m=new JSONObject();try{m.put("k",tool);m.put("x",x);m.put("y",y);m.put("c",ink);m.put("r",Math.max(.002,Math.min(.045,dp(13)*size/(scale()*bw))));m.put("s",stamp);if(tool==4||tool==5)m.put("p",new JSONArray().put(x).put(y));}catch(Exception ignored){}return m;}
        void extend(float x,float y){if(pending==null||!inside(x,y))return;JSONArray p=pending.optJSONArray("p");if(p!=null)try{p.put(x);p.put(y);}catch(Exception ignored){}}
        void erase(float x,float y){float best=dp(24)/scale();int idx=-1;for(int i=marks.size()-1;i>=0;i--){JSONObject m=marks.get(i);JSONArray p=m.optJSONArray("p");float d=(float)Math.hypot((x-m.optDouble("x"))*bw,(y-m.optDouble("y"))*bh);if(p!=null)for(int j=0;j+1<p.length();j+=2)d=Math.min(d,(float)Math.hypot((x-p.optDouble(j))*bw,(y-p.optDouble(j+1))*bh));if(d<best){best=d;idx=i;}}if(idx>=0){checkpoint();marks.remove(idx);save();invalidate();}}
        float distance(MotionEvent e){return (float)Math.hypot(e.getX(0)-e.getX(1),e.getY(0)-e.getY(1));}
        void bound(){float w=bw*scale(),h=bh*scale();tx=w<=getWidth()?(getWidth()-w)/2:Math.min(0,Math.max(getWidth()-w,tx));ty=h<=getHeight()?(getHeight()-h)/2:Math.min(0,Math.max(getHeight()-h,ty));}
        @Override public boolean onTouchEvent(MotionEvent e){if(bmp==null)return true;float x=e.getX(),y=e.getY();switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN: multi=false;drag=false;downX=lastX=x;downY=lastY=y;if((tool==4||tool==5)&&inside(nx(x),ny(y)))pending=mark(nx(x),ny(y));invalidate();return true;
            case MotionEvent.ACTION_POINTER_DOWN: multi=true;pending=null;dist=distance(e);midX=(e.getX(0)+e.getX(1))/2;midY=(e.getY(0)+e.getY(1))/2;invalidate();return true;
            case MotionEvent.ACTION_MOVE: if(e.getPointerCount()>=2){float d=distance(e),mx=(e.getX(0)+e.getX(1))/2,my=(e.getY(0)+e.getY(1))/2;if(dist>0){float old=scale();zoom=Math.max(1,Math.min(12,zoom*d/dist));float ratio=scale()/old;tx=mx-(midX-tx)*ratio;ty=my-(midY-ty)*ratio;bound();}dist=d;midX=mx;midY=my;}else if(!multi){if(Math.hypot(x-downX,y-downY)>dp(6))drag=true;if(tool==0){tx+=x-lastX;ty+=y-lastY;bound();}else if(tool==4||tool==5)extend(nx(x),ny(y));lastX=x;lastY=y;}invalidate();return true;
            case MotionEvent.ACTION_POINTER_UP: multi=true;return true;
            case MotionEvent.ACTION_UP: if(!multi){if(pending!=null){extend(nx(x),ny(y));checkpoint();marks.add(pending);save();}else if(!drag&&inside(nx(x),ny(y))){if(tool==6)erase(nx(x),ny(y));else if(tool>=1&&tool<=3){checkpoint();marks.add(mark(nx(x),ny(y)));save();}}}pending=null;invalidate();performClick();return true;
            case MotionEvent.ACTION_CANCEL:pending=null;invalidate();return true;
        }return true;}
        @Override public boolean performClick(){super.performClick();return true;}
    }
}
