package studio.kinetic;

import org.bson.Document;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class ContentTest {
    private Document scene(Document... parts){
        return new Document("title","Optics bench").append("gravity",0).append("grid",true)
            .append("allowGravity",false).append("allowSwitch",false).append("objects",List.of(parts));
    }
    private Document mirror(){
        return new Document("id","mirror-1").append("name","Return mirror").append("type","mirror")
            .append("x",340).append("y",210).append("layer",1).append("color","#789abc")
            .append("angle",30).append("length",120).append("adjustable","angle");
    }
    @Test void savedApparatusReconstructsAndDropsRuntimeFields(){
        Document source=mirror().append("current",12);
        Document result=Content.scene(scene(source)).getList("objects",Document.class).get(0);
        assertEquals("angle",result.getString("adjustable"));
        assertEquals(120,result.getDouble("length"));
        assertFalse(result.containsKey("current"));
        assertEquals(result,Content.scene(scene(result)).getList("objects",Document.class).get(0));
    }
    @Test void rejectsNonphysicalPropertiesAndDuplicateIdentities(){
        assertThrows(Platform.Failure.class,()->Content.scene(scene(mirror().append("adjustable","voltage"))));
        assertThrows(Platform.Failure.class,()->Content.scene(scene(mirror().append("angle",Double.NaN))));
        assertThrows(Platform.Failure.class,()->Content.scene(scene(mirror(),mirror())));
    }
    @Test void rejectsWiresConnectedToOpticalObjects(){
        Document wire=new Document("id","wire-1").append("name","Lead").append("type","wire").append("x",0).append("y",0)
            .append("layer",0).append("color","#345678").append("from","mirror-1").append("to","").append("fromPort","A").append("toPort","B");
        assertThrows(Platform.Failure.class,()->Content.scene(scene(mirror(),wire)));
    }
}
