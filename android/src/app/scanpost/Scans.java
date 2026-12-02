package app.scanpost;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.util.AtomicFile;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import org.json.*;

final class Scans {
    static File draft(Context c){File d=new File(c.getFilesDir(),"pages"); d.mkdirs();return d;}
    static File queue(Context c){File d=new File(c.getFilesDir(),"outbox");d.mkdirs();return d;}
    static File[] pages(Context c){File[] pages=draft(c).listFiles((d,n)->n.endsWith(".jpg"));if(pages==null)return new File[0];Arrays.sort(pages);return pages;}
    static void page(Context c,ImageDecoder.Source src)throws Exception {
        File[] old=pages(c);
        if(old.length>=24)throw new IOException("A scan holds up to 24 pages.");
        int index=old.length==0?1:Integer.parseInt(old[old.length-1].getName().substring(0,6))+1;
        Bitmap bitmap=ImageDecoder.decodeBitmap(src,(decoder,info,s)->{
            int w=info.getSize().getWidth(),h=info.getSize().getHeight(); double scale=Math.min(1,2600.0/Math.max(w,h));
            decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
            decoder.setTargetSize(Math.max(1,(int)(w*scale)),Math.max(1,(int)(h*scale)));
        });
        File pending=new File(draft(c),"page.tmp");
        try(FileOutputStream out=new FileOutputStream(pending)){
            if(!bitmap.compress(Bitmap.CompressFormat.JPEG,89,out))throw new IOException("Could not save page");
            out.getFD().sync();
        } finally {bitmap.recycle();}
        Files.move(pending.toPath(),new File(draft(c),String.format(Locale.ROOT,"%06d.jpg",index)).toPath(),StandardCopyOption.ATOMIC_MOVE);
    }
    static void write(File f,JSONObject json)throws Exception {
        AtomicFile a=new AtomicFile(f);FileOutputStream out=a.startWrite();
        try{out.write(json.toString().getBytes("UTF-8"));a.finishWrite(out);}catch(Exception e){a.failWrite(out);throw e;}
    }
    static JSONObject read(File f)throws Exception{return new JSONObject(new String(new AtomicFile(f).readFully(),"UTF-8"));}
    static void remove(File f)throws IOException {
        if(f.isDirectory()){File[] children=f.listFiles();if(children==null)throw new IOException("Cannot read local queue");for(File child:children)remove(child);}
        Files.deleteIfExists(f.toPath());
    }
    static void clearDraft(Context c)throws IOException{remove(draft(c));Files.deleteIfExists(Capture.file(c).toPath());}
    static void enqueue(Context c,String title,String tags)throws Exception {
        File[] pages=pages(c);if(pages.length==0)throw new IOException("Add a page first.");
        String id=c.getSharedPreferences("draft",0).getString("id",null);
        if(id==null){id=UUID.randomUUID().toString();if(!c.getSharedPreferences("draft",0).edit().putString("id",id).commit())throw new IOException("Could not save draft");}
        File ready=new File(queue(c),id), temp=new File(queue(c),"."+id);
        if(!ready.exists()){
            temp.mkdirs(); File pdf=new File(temp,"scan.pdf");
            PdfPages.write(pages,pdf);
            if(pdf.length()>64L*1024*1024){remove(temp);throw new IOException("This PDF exceeds 64 MiB. Use fewer pages.");}
            JSONObject state=new JSONObject().put("title",title).put("tags",tags).put("id",id).put("server",Access.base(c));
            write(new File(temp,"state.json"),state);
            Files.move(temp.toPath(),ready.toPath(),StandardCopyOption.ATOMIC_MOVE);
        }
        finishDraft(c);
    }
    static void finishDraft(Context c)throws IOException{clearDraft(c);c.getSharedPreferences("draft",0).edit().clear().commit();}
}
