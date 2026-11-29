package studio.kinetic;

import com.mongodb.*;
import com.mongodb.client.*;
import com.mongodb.client.model.IndexOptions;
import org.bson.Document;
import java.nio.file.*;
import java.util.concurrent.TimeUnit;
import static com.mongodb.client.model.Indexes.ascending;

@org.springframework.stereotype.Component
final class Database {
    private MongoClient connection;
    private volatile MongoDatabase database;
    synchronized MongoDatabase get() {
        if(database!=null) return database;
        String url=System.getenv("MONGODB_URL");
        if(url==null || url.isBlank()) {
            try {
                for(String line:Files.readAllLines(Path.of(".env"))) {
                    String[] parts=line.strip().split("=",2);
                    if(parts.length==2 && parts[0].strip().equals("MONGODB_URL")) {
                        url=parts[1].strip();
                        if(url.length()>1 && (url.startsWith("\"") && url.endsWith("\"") || url.startsWith("'") && url.endsWith("'"))) url=url.substring(1,url.length()-1);
                        break;
                    }
                }
            } catch(java.io.IOException ignored) {}
        }
        if(url==null || url.isBlank()) throw new Platform.Failure(503,"Add MONGODB_URL to the server .env file to enable accounts and courses.");
        MongoClient client=null;
        try {
            ConnectionString connection=new ConnectionString(url);
            var settings=MongoClientSettings.builder().applyConnectionString(connection)
                .applyToClusterSettings(c->c.serverSelectionTimeout(4,TimeUnit.SECONDS)).build();
            client=MongoClients.create(settings);
            var db=client.getDatabase(connection.getDatabase()==null?"fulcrum":connection.getDatabase());
            db.getCollection("fl_users").createIndex(ascending("email"),new IndexOptions().unique(true));
            db.getCollection("fl_sessions").createIndex(ascending("expires"),new IndexOptions().expireAfter(0L,TimeUnit.SECONDS));
            this.connection=client;
            database=db;
            return db;
        } catch(RuntimeException failure) {
            if(client!=null) client.close();
            throw new Platform.Failure(503,"The course database is unavailable. Check the server connection and try again.");
        }
    }
    @jakarta.annotation.PreDestroy
    synchronized void close(){if(connection!=null)connection.close();database=null;}
    MongoCollection<Document> collection(String name) {return get().getCollection("fl_"+name);}
}
