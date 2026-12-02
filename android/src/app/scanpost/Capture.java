package app.scanpost;
import android.content.*;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.*;

public final class Capture extends ContentProvider {
    static final Uri URI = Uri.parse("content://app.scanpost.capture/page.jpg");
    static File file(Context c) {return new File(c.getFilesDir(),"capture.jpg");}
    public boolean onCreate(){return true;}
    private void check(Uri u){if(!URI.equals(u))throw new IllegalArgumentException("Unknown page");}
    public String getType(Uri u){check(u);return "image/jpeg";}
    public ParcelFileDescriptor openFile(Uri u,String mode)throws FileNotFoundException{
        check(u);return ParcelFileDescriptor.open(file(getContext()),ParcelFileDescriptor.parseMode(mode));
    }
    public Cursor query(Uri u,String[] cols,String sel,String[] args,String sort){
        check(u); if(cols==null)cols=new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE};
        MatrixCursor cursor=new MatrixCursor(cols); MatrixCursor.RowBuilder row=cursor.newRow();
        for(String col:cols)row.add(OpenableColumns.DISPLAY_NAME.equals(col)?"page.jpg":OpenableColumns.SIZE.equals(col)?file(getContext()).length():null);
        return cursor;
    }
    public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}
    public int update(Uri u,ContentValues v,String s,String[] a){throw new UnsupportedOperationException();}
    public int delete(Uri u,String s,String[] a){throw new UnsupportedOperationException();}
}
