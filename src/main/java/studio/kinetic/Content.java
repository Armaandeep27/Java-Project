package studio.kinetic;

import org.bson.Document;
import java.util.*;
import java.nio.charset.StandardCharsets;

final class Content {
    static final Document schema;
    static {
        try(var in=Content.class.getResourceAsStream("/platform/apparatus.json")) {
            schema=Document.parse(new String(in.readAllBytes(),StandardCharsets.UTF_8));
        } catch(Exception e) {throw new ExceptionInInitializerError(e);}
    }
    static void require(boolean ok,String message) {if(!ok) throw new Platform.Failure(400,message);}
    static String text(Document d,String key,int limit,boolean required) {
        Object v=d.getOrDefault(key,"");require(v instanceof String,"Invalid "+key);
        String s=((String)v).strip();require(s.length()<=limit && (!required || !s.isEmpty()),"Check "+key);return s;
    }
    static String id(Document d,String key) {
        String s=text(d,key,36,true);require(s.matches("[a-zA-Z0-9_-]{1,36}"),"Invalid identifier");return s;
    }
    static List<Document> rows(Document d,String key,int limit) {
        Object a=d.get(key);require(a instanceof List<?> && ((List<?>)a).size()<=limit,"Invalid "+key);
        List<Document> out=new ArrayList<>();
        for(Object o:(List<?>)a){require(o instanceof Document,"Invalid "+key);out.add((Document)o);}return out;
    }
    static String choice(Document d,String key,String... options) {
        String s=text(d,key,80,true);require(Arrays.asList(options).contains(s),"Invalid "+key);return s;
    }
    static double number(Document d,String key,double min,double max) {
        Object v=d.get(key);require(v instanceof Number,"Invalid "+key);
        double n=((Number)v).doubleValue();require(Double.isFinite(n)&&n>=min&&n<=max,"Out of range: "+key);return n;
    }
    static boolean flag(Document d,String key) {require(d.get(key) instanceof Boolean,"Invalid "+key);return d.getBoolean(key);}
    static Document scene(Document input) {
        Document out=new Document("title",text(input,"title",120,true)).append("gravity",number(input,"gravity",-20,20))
            .append("allowGravity",flag(input,"allowGravity")).append("allowSwitch",flag(input,"allowSwitch")).append("grid",flag(input,"grid"));
        List<Document> objects=new ArrayList<>();Map<String,String> ids=new HashMap<>();
        Document types=schema.get("types",Document.class),ranges=schema.get("ranges",Document.class);
        for(Document row:rows(input,"objects",96)) {
            String type=text(row,"type",20,true),uid=id(row,"id");
            require(types.containsKey(type)&&ids.put(uid,type)==null,"Invalid or duplicate apparatus");
            Document item=new Document("type",type).append("id",uid).append("name",text(row,"name",80,true));
            for(String f:types.get(type,Document.class).getList("fields",String.class)) {
                Object v;
                if(ranges.containsKey(f)) {
                    List<?> r=(List<?>)ranges.get(f);v=number(row,f,((Number)r.get(0)).doubleValue(),((Number)r.get(1)).doubleValue());
                } else if(f.equals("color")) {v=text(row,f,7,true);require(v.toString().matches("#[a-fA-F0-9]{6}"),"Invalid color");}
                else if(f.equals("closed")) v=flag(row,f);
                else if(f.endsWith("Port")) v=choice(row,f,"A","B");
                else v=text(row,f,f.equals("text")?240:36,false);
                item.append(f,v);
            }
            if(Set.of("block","cart","weight","sphere").contains(type))item.append("fixed",row.containsKey("fixed")&&flag(row,"fixed"));
            String adjustable=text(row,"adjustable",20,false);
            require(adjustable.isEmpty() || item.containsKey(adjustable) && Set.of("mass","countermass","friction","voltage","capacitance","resistance","focal","index","stiffness","length","angle").contains(adjustable),"Invalid student control");
            item.append("adjustable",adjustable);
            objects.add(item);
        }
        for(Document o:objects) if(o.getString("type").equals("wire")) for(String end:List.of("from","to")) {
            String dest=o.getString(end);
            require(dest.isEmpty() || ids.containsKey(dest) && !ids.get(dest).equals("wire") && types.get(ids.get(dest),Document.class).getString("group").equals("Electricity"),"Invalid wire terminal");
        }
        return out.append("objects",objects);
    }
    static Document course(Document in) {
        Document out=new Document("title",text(in,"title",120,true)).append("description",text(in,"description",2400,true))
            .append("category",choice(in,"category","Mechanics","Electricity","Optics","General science"))
            .append("difficulty",choice(in,"difficulty","Introductory","Intermediate","Advanced"))
            .append("cover",choice(in,"cover","mechanics","electricity","optics","general"));
        List<Document> lessons=new ArrayList<>();Set<String> ids=new HashSet<>();
        for(Document row:rows(in,"lessons",32)) {
            String uid=id(row,"id");require(ids.add(uid),"Duplicate lesson");
            Document l=new Document("id",uid).append("title",text(row,"title",120,true)).append("simulation",text(row,"simulation",36,false));
            for(String k:List.of("objectives","instructions","observations","questions")) l.append(k,text(row,k,5000,false));
            List<Document> notes=new ArrayList<>();
            for(Document block:rows(row,"notes",100)){
                Document n=new Document("kind",choice(block,"kind","p","h2","li","callout","toggle"));
                if(n.getString("kind").equals("toggle"))n.append("summary",text(block,"summary",300,true));
                List<Document> runs=new ArrayList<>();
                for(Document run:rows(block,"runs",100)){
                    Document span=new Document("text",textRun(run)).append("bold",flag(run,"bold")).append("italic",flag(run,"italic"));
                    if(run.containsKey("href")){
                        String href=text(run,"href",2048,true);
                        java.net.URI uri;
                        try{uri=java.net.URI.create(href);}catch(IllegalArgumentException ex){throw new Platform.Failure(400,"Invalid lesson link");}
                        require(("https".equalsIgnoreCase(uri.getScheme())||"http".equalsIgnoreCase(uri.getScheme()))&&uri.getHost()!=null&&uri.getUserInfo()==null,"Use an http or https lesson link");
                        span.append("href",href);
                    }
                    runs.add(span);
                }
                notes.add(n.append("runs",runs));
            }
            lessons.add(l.append("notes",notes));
        }
        return out.append("lessons",lessons);
    }
    private static String textRun(Document d){Object s=d.get("text");require(s instanceof String && ((String)s).length()<=6000,"Invalid note");return (String)s;}
}
