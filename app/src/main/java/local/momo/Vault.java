package local.momo;
import android.content.*;
import android.database.*;
import android.database.sqlite.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;

final class Vault extends SQLiteOpenHelper {
    static final ExecutorService io=Executors.newSingleThreadExecutor();
    private static Vault instance;
    static synchronized Vault get(Context c){
        if(instance==null)instance=new Vault(c.getApplicationContext());
        return instance;
    }
    final Context app;
    private Vault(Context c){super(c,"inbox.db",null,1);app=c;}
    public void onCreate(SQLiteDatabase db){
        db.execSQL("CREATE TABLE inbox(id INTEGER PRIMARY KEY AUTOINCREMENT, source TEXT, body TEXT, stamp INTEGER, pin INTEGER, UNIQUE(source,body,stamp))");
    }
    public void onUpgrade(SQLiteDatabase db,int from,int to){}
    void prune(){
        long cutoff=System.currentTimeMillis()-30L*86400000;
        StringBuilder filter=new StringBuilder("pin=0 AND stamp<?");
        for(String key:Alerts.prefs(app).getAll().keySet())filter.append(" AND id!=").append(Long.parseLong(key));
        getWritableDatabase().delete("inbox",filter.toString(),new String[]{""+cutoff});
    }
    long add(String source,String body,long time,boolean pin){
        if(body.isBlank()||(!pin&&time<System.currentTimeMillis()-30L*86400000))return -1;
        ContentValues v=new ContentValues();
        v.put("source",source);v.put("body",body);v.put("stamp",time);v.put("pin",pin?1:0);
        long id=getWritableDatabase().insertWithOnConflict("inbox",null,v,SQLiteDatabase.CONFLICT_IGNORE);
        if(id>0)MomoWidget.changed(app);
        return id;
    }
    Index find(long id){
        try(Cursor c=getReadableDatabase().rawQuery("SELECT * FROM inbox WHERE id=?",new String[]{""+id})){
            if(!c.moveToFirst())return null;
            return new Index(id,c.getString(1),c.getString(2),LocalDateTime.ofInstant(
                Instant.ofEpochMilli(c.getLong(3)),ZoneId.systemDefault()),c.getInt(4)==1);
        }
    }
    List<Index> all(){
        prune();
        ArrayList<Index> list=new ArrayList<>();
        try(Cursor c=getReadableDatabase().rawQuery("SELECT * FROM inbox ORDER BY stamp DESC,id DESC",null)){
            while(c.moveToNext())list.add(new Index(c.getLong(0),c.getString(1),c.getString(2),
                LocalDateTime.ofInstant(Instant.ofEpochMilli(c.getLong(3)),ZoneId.systemDefault()),c.getInt(4)==1));
        }
        return list;
    }
    void remove(long id){
        getWritableDatabase().delete("inbox",id<0?null:"id="+id,null);
        SharedPreferences.Editor e=MomoWidget.prefs(app).edit();
        if(id<0)e.clear();else e.remove("done:"+id);
        e.apply();MomoWidget.changed(app);
    }
}
