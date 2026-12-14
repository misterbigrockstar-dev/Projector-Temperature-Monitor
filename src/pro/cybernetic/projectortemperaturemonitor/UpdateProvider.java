package pro.cybernetic.projectortemperaturemonitor;
import android.content.*;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.File;
import java.io.FileNotFoundException;

public final class UpdateProvider extends ContentProvider {
 @Override public boolean onCreate(){return true;}
 private File file(Uri uri){
  if(!("content://"+getContext().getPackageName()+".update/apk").equals(uri.toString()))throw new SecurityException("Invalid update URI");
  return Updater.apkFile(getContext());
 }
 @Override public String getType(Uri uri){file(uri);return "application/vnd.android.package-archive";}
 @Override public ParcelFileDescriptor openFile(Uri uri,String mode)throws FileNotFoundException{
  if(!"r".equals(mode))throw new SecurityException("Read only");
  return ParcelFileDescriptor.open(file(uri),ParcelFileDescriptor.MODE_READ_ONLY);
 }
 @Override public Cursor query(Uri uri,String[] projection,String selection,String[] args,String sort){
  File f=file(uri);
  String[] cols=projection==null?new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE}:projection;
  Object[] row=new Object[cols.length];
  for(int n=0;n<cols.length;n++){
   if(OpenableColumns.DISPLAY_NAME.equals(cols[n]))row[n]="PTM-update.apk";
   else if(OpenableColumns.SIZE.equals(cols[n]))row[n]=f.length();
  }
  MatrixCursor c=new MatrixCursor(cols);
  c.addRow(row);return c;
 }
 @Override public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}
 @Override public int update(Uri u,ContentValues v,String s,String[] a){throw new UnsupportedOperationException();}
 @Override public int delete(Uri u,String s,String[] a){throw new UnsupportedOperationException();}
}
