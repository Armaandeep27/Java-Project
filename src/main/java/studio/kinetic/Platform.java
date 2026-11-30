package studio.kinetic;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.*;
import org.springframework.beans.factory.annotation.Value;
import com.mongodb.*;
import com.mongodb.client.*;
import com.mongodb.client.model.*;
import static com.mongodb.client.model.Filters.*;
import static com.mongodb.client.model.Updates.*;
import static studio.kinetic.Content.*;
import org.bson.Document;
import org.bson.conversions.Bson;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.util.*;

@RestController
final class Platform {
    static final class Failure extends RuntimeException {
        final int status;
        Failure(int status,String message){super(message);this.status=status;}
    }
    private final Database db;
    private static final String ADMIN = "admin";
    private final String adminPassword;
    Platform(Database db, @Value("${fulcrum.admin-password:}") String configuredPassword,
             @Value("${server.address:}") String address, @Value("${fulcrum.public-origin:}") String publicOrigin) {
        this.db = db;
        boolean local = publicOrigin.isBlank() && Set.of("127.0.0.1", "::1", "localhost").contains(address);
        String password = configuredPassword.isBlank() && local ? "admin123" : configuredPassword;
        this.adminPassword = local || (!password.isBlank() && !password.equals("admin123")) ? password : "";
    }
    private final SecureRandom random=new SecureRandom();
    private final ArrayDeque<Long> attempts=new ArrayDeque<>();
    private static final Document OK=new Document("ok",true);
    private MongoCollection<Document> col(String name){return db.collection(name);}
    private static String uid(){return UUID.randomUUID().toString();}
    private String token(int n){byte[] bytes=new byte[n];random.nextBytes(bytes);return HexFormat.of().formatHex(bytes);}
    private static String digest(String value){
        try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));}
        catch(GeneralSecurityException e){throw new IllegalStateException(e);}
    }
    private static byte[] hash(String password,String salt){
        PBEKeySpec spec=new PBEKeySpec(password.toCharArray(),HexFormat.of().parseHex(salt),600000,256);
        try{return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();}
        catch(GeneralSecurityException e){throw new IllegalStateException(e);}finally{spec.clearPassword();}
    }
    @RequestMapping(value="/api/**",method={RequestMethod.GET,RequestMethod.POST})
    public void handle(HttpServletRequest req,HttpServletResponse res)throws IOException {
        String route=req.getRequestURI().substring(5);
        int status=200;Document result;
        try {
            String method=req.getMethod();
            if(!Set.of("GET","POST").contains(method))throw new Failure(405,"Unsupported method");
            Document data=new Document();
            if(method.equals("POST")){
                String origin=req.getHeader("Origin");
                if(origin!=null && !origin.equals(req.getAttribute("fulcrum.publicOrigin")!=null?req.getAttribute("fulcrum.publicOrigin"):"http://"+req.getHeader("Host")))throw new Failure(403,"Invalid origin");
                String mime=req.getHeader("Content-Type");
                require(mime!=null&&mime.split(";")[0].equals("application/json"),"Send JSON data");
                byte[] body=req.getInputStream().readNBytes(600001);require(body.length<=600000,"Document exceeds the size limit");
                try{data=Document.parse(new String(body,StandardCharsets.UTF_8));}catch(RuntimeException e){throw new Failure(400,"Invalid JSON");}
            }
            String cookie=Optional.ofNullable(req.getHeader("Cookie")).orElse("");
            String session=Arrays.stream(cookie.split(";")).map(String::trim).filter(s->s.matches("fulcrum=(?:a\\.)?[0-9a-f]{64}")).map(s->sessionKey(s.substring(8))).findFirst().orElse("");
            result=route(res,method,route.split("/",-1),data,session);
        } catch(Failure e){status=e.status;result=new Document("error",e.getMessage());}
        catch(MongoWriteException e){status=e.getError().getCode()==11000?409:503;result=new Document("error",status==409?"This account or record already exists.":"The database could not save this change.");}
        catch(MongoException e){status=503;result=new Document("error","Database unavailable. Try again shortly.");}
        byte[] bytes=result.toJson().getBytes(StandardCharsets.UTF_8);
        res.setStatus(status);res.setContentType("application/json; charset=utf-8");res.getOutputStream().write(bytes);
    }
    private Document account(String session){
        if(session.isEmpty())return null;
        var entry=col("sessions").find(and(eq("_id",session),gt("expires",new Date()))).first();
        if(entry==null)return null;
        if(session.startsWith("admin:") && ADMIN.equals(entry.getString("user")) && !adminPassword.isEmpty())
            return new Document("_id",ADMIN).append("name",ADMIN).append("role",ADMIN);
        return col("users").find(and(eq("_id",entry.getString("user")),in("role","teacher","student")))
            .projection(Projections.include("name","role")).first();
    }
    private final Map<String,ArrayDeque<Long>> accountAttempts=new HashMap<>();
    private synchronized void limitAuth(String key){
        long now=System.currentTimeMillis();
        while(!attempts.isEmpty()&&attempts.peek()<now-60000)attempts.remove();
        accountAttempts.values().removeIf(times->{while(!times.isEmpty()&&times.peek()<now-60000)times.remove();return times.isEmpty();});
        if(attempts.size()>=600)throw new Failure(429,"Too many sign-in attempts. Try again in a minute.");
        var recent=accountAttempts.computeIfAbsent(key,ignored->new ArrayDeque<>());
        if(recent.size()>=12)throw new Failure(429,"Too many attempts for this account. Try again in a minute.");
        recent.add(now);attempts.add(now);
    }
    private String secureCookie(){
        var attributes=(org.springframework.web.context.request.ServletRequestAttributes)org.springframework.web.context.request.RequestContextHolder.currentRequestAttributes();
        return attributes.getRequest().getAttribute("fulcrum.publicOrigin")!=null?"; Secure":"";
    }
    private Document adminLogin(HttpServletResponse res, Document data, String previousSession) {
        limitAuth(ADMIN);
        String username = text(data,"username",80,true);
        String password = data.get("password") instanceof String value ? value : "";
        if (!ADMIN.equals(username) || adminPassword.isEmpty() || password.length() > 256 ||
                !MessageDigest.isEqual(adminPassword.getBytes(StandardCharsets.UTF_8), password.getBytes(StandardCharsets.UTF_8))) {
            throw new Failure(401,"Username or password is incorrect");
        }
        return startSession(res,ADMIN,previousSession);
    }

    // Bind admin cookies to the configured credential even when installations share a database.
    private String sessionKey(String raw) {
        return raw.startsWith("a.") ? "admin:" + digest(raw + "/" + adminPassword) : digest(raw);
    }
    private Document authenticate(HttpServletResponse res,Document d,boolean register,String previousSession) {
        String email=text(d,"email",254,true).toLowerCase(Locale.ROOT), password=d.get("password") instanceof String s?s:"";
        require(email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+") && password.length()<=256,"Enter a valid email and password");
        String emailKey="sha256:"+digest("fulcrum/email/"+email);
        limitAuth(emailKey);
        Bson accountEmail=in("email",emailKey,email);
        Document user;
        if(register){
            require(password.length()>=10,"Use a password with at least 10 characters");
            String name=text(d,"name",80,true),role=choice(d,"role","teacher","student"),salt=token(16);
            if(col("users").find(eq("email",email)).projection(Projections.include("_id")).first()!=null)
                throw new Failure(409,"This account already exists.");
            user=new Document("_id",uid()).append("name",name).append("email",emailKey).append("role",role)
                .append("createdAt",System.currentTimeMillis())
                .append("salt",salt).append("hash",HexFormat.of().formatHex(hash(password,salt)));
            col("users").insertOne(user);
        }else{
            user=col("users").find(and(accountEmail,in("role","teacher","student"))).first();
            byte[] calculated=hash(password,user==null?"00".repeat(16):user.getString("salt"));
            if(user==null || !MessageDigest.isEqual(calculated,HexFormat.of().parseHex(user.getString("hash"))))throw new Failure(401,"Email or password is incorrect");
            if(email.equals(user.getString("email")))col("users").updateOne(and(eq("_id",user.get("_id")),eq("email",email)),set("email",emailKey));
        }
        return startSession(res,user.getString("_id"),previousSession);
    }
    private Document startSession(HttpServletResponse res,String userId,String previousSession) {
        String raw=(ADMIN.equals(userId)?"a.":"")+token(32);
        col("sessions").insertOne(new Document("_id",sessionKey(raw)).append("user",userId).append("expires",new Date(System.currentTimeMillis()+604800000L)));
        if(!previousSession.isEmpty())col("sessions").deleteOne(eq("_id",previousSession));
        res.addHeader("Set-Cookie","fulcrum="+raw+"; Path=/; HttpOnly; SameSite=Strict; Max-Age=604800"+secureCookie());return OK;
    }
    private static void role(Document u,String role){if(!role.equals(u.getString("role")))throw new Failure(403,"This action belongs to the "+role+" workspace");}
    private static Document found(Document d){if(d==null)throw new Failure(404,"This record is unavailable");return d;}
    private Document route(HttpServletResponse res,String method,String[] parts,Document d,String session){
        boolean post=method.equals("POST");String root=parts[0],id=parts.length>1?parts[1]:"",action=parts.length>2?parts[2]:"";
        if(parts.length>3)throw new Failure(404,"Unknown route");
        if(post && root.equals("auth") && parts.length==2){
            if(id.equals("admin"))return adminLogin(res,d,session);
            if(id.equals("register")||id.equals("login"))return authenticate(res,d,id.equals("register"),session);
            if(id.equals("logout")){if(!session.isEmpty())col("sessions").deleteOne(eq("_id",session));res.addHeader("Set-Cookie","fulcrum=; Path=/; HttpOnly; SameSite=Strict; Max-Age=0"+secureCookie());return OK;}
        }
        Document u=account(session);
        if(!post && root.equals("me"))return new Document("user",u);
        if(!post && root.equals("catalog")){
            if(id.isEmpty()){
                List<Document> items=new ArrayList<>();
                for(Document c:col("courses").find(exists("published")).projection(Projections.include("published.title","published.description","published.cover","published.category","published.difficulty","published.lessons.title","author"))) items.add(summary(c)); 
                return new Document("items",items);
            }
            Document c=published(id),s=summary(c);
            s.append("joined",u!=null && enrollment(u.getString("_id"),id)!=null);return s;
        }
        if(u==null)throw new Failure(401,"Sign in to continue");
        if(root.equals("admin") && parts.length==1 && !post)return admin(u);
        if(root.equals("studio") || root.equals("teach"))return authoring(u,root,id,action,d,post);
        if(root.equals("learn"))return learning(u,id,action,d,post);
        throw new Failure(404,"Unknown action");
    }
    private Document authoring(Document u,String root,String id,String action,Document d,boolean post){
            String user=u.getString("_id");
            role(u,"teacher");boolean studio=root.equals("studio");var collection=col(studio?"scenes":"courses");
            Bson owner=eq("owner",user);
            if(id.isEmpty() && !post)return new Document("items",collection.find(owner).projection(Projections.include("draft.title","revision","live","draft.cover","draft.category","draft.lessons.title")).into(new ArrayList<>()));
            if(post && (action.isEmpty() || action.equals("save"))){
                Document draft=studio?scene(d):course(d);
                if(!studio)for(Document l:draft.getList("lessons",Document.class))if(!l.getString("simulation").isEmpty())ownedScene(user,l.getString("simulation"));
                if(id.isEmpty()){
                    String key=uid();collection.insertOne(new Document("_id",key).append("owner",user).append("author",u.getString("name")).append("draft",draft).append("revision",1).append("live",false));return new Document("id",key).append("revision",1);
                }
                Bson match=and(owner,eq("_id",id),eq("revision",(int)number(d,"revision",1,Integer.MAX_VALUE)));
                if(collection.updateOne(match,combine(set("draft",draft),inc("revision",1))).getMatchedCount()!=1)throw new Failure(409,"This draft changed or is unavailable. Reload before saving.");
                return new Document("id",id).append("revision",((Number)d.get("revision")).intValue()+1);
            }
            Document record=found(collection.find(and(owner,eq("_id",id))).first());
            if(!post && action.isEmpty()){record.remove("published");return record;}
            if(!studio && !post && action.equals("roster")){
                List<Document> list=new ArrayList<>();for(Document e:col("enrollments").find(eq("course",id))) {
                    Document student=col("users").find(eq("_id",e.getString("student"))).projection(Projections.include("name")).first();
                    if(student!=null)list.add(student);
                }return new Document("items",list);
            }
            if(!studio && post){
                Bson match=and(owner,eq("_id",id),eq("revision",(int)number(d,"revision",1,Integer.MAX_VALUE)));
                if(action.equals("delete")){
                    if(collection.deleteOne(match).getDeletedCount()!=1)throw new Failure(409,"Reload the course first.");
                    col("enrollments").deleteMany(eq("course",id));return OK;
                }
                if(action.equals("publish") || action.equals("unpublish")){
                    Document snapshot=record.get("draft",Document.class);
                    boolean publish=action.equals("publish");
                    if(publish){
                        var lessons=snapshot.getList("lessons",Document.class);require(!lessons.isEmpty(),"Add a lesson before publishing");
                        for(Document l:lessons)if(!l.getString("simulation").isEmpty())l.put("scene",ownedScene(user,l.getString("simulation")).get("draft"));
                        require(snapshot.toJson().getBytes(StandardCharsets.UTF_8).length<7000000,"Course exceeds the publication size limit");
                    }
                    if(collection.updateOne(match,combine(publish?set("published",snapshot):unset("published"),set("live",publish),inc("revision",1))).getMatchedCount()!=1)throw new Failure(409,"Reload the course first");
                    return OK;
                }
            }
        throw new Failure(404,"Unknown authoring action");
    }
    private Document learning(Document u,String id,String action,Document d,boolean post){
            String user=u.getString("_id");
            role(u,"student");
            if(!post && id.isEmpty()){
                List<Document> items=new ArrayList<>();for(Document e:col("enrollments").find(eq("student",user))){
                    Document c=col("courses").find(and(eq("_id",e.getString("course")),exists("published"))).first();
                    if(c!=null)items.add(summary(c).append("completed",e.get("completed")));
                }return new Document("items",items);
            }
            Document c=published(id),published=c.get("published",Document.class);
            String key=user+"."+id;
            if(post && action.equals("join")){
                col("enrollments").updateOne(eq("_id",key),combine(setOnInsert("student",user),setOnInsert("course",id),setOnInsert("completed",List.of())),new UpdateOptions().upsert(true));return OK;
            }
            Document enroll=enrollment(user,id);if(enroll==null)throw new Failure(403,"Join the course to open lessons");
            if(!post && action.isEmpty())return published.append("completed",enroll.get("completed")).append("author",c.get("author"));
            if(post && action.equals("complete")){
                String lesson=id(d,"lesson");require(published.getList("lessons",Document.class).stream().anyMatch(l->l.getString("id").equals(lesson)),"Unknown lesson");
                col("enrollments").updateOne(eq("_id",key),addToSet("completed",lesson));return OK;
            }
        throw new Failure(404,"Unknown learning action");
    }
    private Document admin(Document user) {
        role(user,"admin");
        var users = col("users");
        long students = users.countDocuments(eq("role","student"));
        long teachers = users.countDocuments(eq("role","teacher"));
        var recentUsers = users.find(in("role","student","teacher"))
            .sort(Sorts.orderBy(Sorts.descending("createdAt"), Sorts.ascending("name","_id")))
            .projection(Projections.fields(Projections.include("name","role","createdAt"), Projections.excludeId()))
            .limit(10).into(new ArrayList<>());

        var courses = col("courses");
        long published = courses.countDocuments(exists("published"));
        long drafts = courses.countDocuments(exists("published",false));

        // Enrollment records hold a set of completed lesson IDs. Older records may omit it.
        Document lessonCount = new Document("$size", new Document("$ifNull", List.of("$completed",List.of())));
        Document progress = col("enrollments").aggregate(List.of(
            Aggregates.project(Projections.computed("lessonCount",lessonCount)),
            Aggregates.group(null, Accumulators.sum("totalEnrollments",1),
                Accumulators.sum("completedLessons","$lessonCount"),
                Accumulators.sum("startedEnrollments",new Document("$cond",List.of(
                    new Document("$gt",List.of("$lessonCount",0)),1,0))))
        )).first();
        if (progress == null) {
            progress = new Document("totalEnrollments",0).append("completedLessons",0).append("startedEnrollments",0);
        }
        progress.remove("_id");
        return progress.append("students",students).append("teachers",teachers)
            .append("admins",1).append("totalUsers",students + teachers + 1)
            .append("publishedCourses",published).append("draftCourses",drafts)
            .append("totalCourses",published + drafts).append("totalScenes",col("scenes").countDocuments())
            .append("recentUsers",recentUsers);
    }
    private Document ownedScene(String owner,String id){return found(col("scenes").find(and(eq("_id",id),eq("owner",owner))).first());}
    private Document published(String id){return found(col("courses").find(and(eq("_id",id),exists("published"))).first());}
    private Document enrollment(String user,String course){return col("enrollments").find(eq("_id",user+"."+course)).first();}
    private Document summary(Document c){
        Document d=new Document(c.get("published",Document.class));
        List<Document> lessons=new ArrayList<>();for(Document l:d.getList("lessons",Document.class))lessons.add(new Document("title",l.getString("title")).append("id",l.getString("id")));
        return d.append("lessons",lessons).append("_id",c.get("_id")).append("author",c.get("author"));
    }
}
