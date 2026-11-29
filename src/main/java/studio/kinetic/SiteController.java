package studio.kinetic;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import studio.kinetic.simulations.Experiment;

@RestController
public class SiteController {
    private final String shell;
    private final String legacyClient;
    SiteController() throws IOException {
        shell=read("platform/index.html");
        legacyClient=read("web/motion.js")+"\n;main();\n";
    }
    private static String read(String path)throws IOException {
        try(var stream=new ClassPathResource(path).getInputStream()){return new String(stream.readAllBytes(),StandardCharsets.UTF_8);}
    }
    @GetMapping(value={"/","/login","/register","/course","/courses","/dashboard","/studio","/teach","/lesson","/admin","/admin/login"},produces="text/html;charset=UTF-8")
    public String platform(){return shell;}
    @GetMapping(value={"/experiments","/"},params="group",produces="text/html;charset=UTF-8")
    public String filtered(@RequestParam("group") int group){
        if(group<0||group>=Catalog.GROUPS.size())throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        return Catalog.shell("Experiment library",Catalog.dashboard(group));
    }
    @GetMapping(value="/experiments",produces="text/html;charset=UTF-8")
    public String library(){return filtered(0);}
    @GetMapping(value="/",params="experiment")
    public ResponseEntity<Void> oldLink(@RequestParam("experiment") String experiment) {
        return ResponseEntity.status(303).header("Location","/experiment/"+find(experiment).id()).build();
    }
    private Experiment find(String id){return Experiment.ALL.stream().filter(e->e.id().equals(id)).findFirst().orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));}
    @GetMapping(value="/experiment/{id}",produces="text/html;charset=UTF-8")
    public String experiment(@PathVariable("id") String id){return Page.render(find(id));}
    @GetMapping(value="/motion.js",produces="application/javascript") public String legacy(){return legacyClient;}
    @GetMapping(value="/mark.svg",produces="image/svg+xml") public String mark(){return Page.MARK;}
    @GetMapping({"/assets/{file}","/assets/art/{file}"})
    public ResponseEntity<ClassPathResource> asset(@PathVariable("file") String file,jakarta.servlet.http.HttpServletRequest req){
        if(!file.matches("[A-Za-z0-9_-]+\\.(js|css|json|svg)"))throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        String folder=req.getRequestURI().startsWith("/assets/art/")?"art/":"";
        var resource=new ClassPathResource("platform/"+folder+file);
        if(!resource.exists())throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        String mime=file.endsWith(".js")?"text/javascript":file.endsWith(".css")?"text/css":file.endsWith(".svg")?"image/svg+xml":"application/json";
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(mime)).body(resource);
    }
}
