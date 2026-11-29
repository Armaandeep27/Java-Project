package studio.kinetic;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.web.context.WebServerInitializedEvent;
import org.springframework.context.event.EventListener;

@SpringBootApplication
public class Lab {
    public static void main(String[] args) {
        if(args.length==1 && args[0].matches("[0-9]+")) args=new String[]{"--server.port="+args[0]};
        SpringApplication.run(Lab.class,args);
    }
    @EventListener
    public void ready(WebServerInitializedEvent event) {
        System.out.println("Fulcrum is running at http://127.0.0.1:"+event.getWebServer().getPort()+"/");
    }
}
