package studio.kinetic;

import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;

@Component
final class RequestPolicy extends OncePerRequestFilter {
    private final java.net.URI publicOrigin;
    RequestPolicy(@org.springframework.beans.factory.annotation.Value("${fulcrum.public-origin:}") String configured){
        publicOrigin=configured.isBlank()?null:java.net.URI.create(configured);
        if(publicOrigin!=null && (!"https".equals(publicOrigin.getScheme()) || publicOrigin.getHost()==null
            || publicOrigin.getUserInfo()!=null || publicOrigin.getQuery()!=null || publicOrigin.getFragment()!=null
            || !publicOrigin.getPath().isEmpty()))throw new IllegalArgumentException("Set fulcrum.public-origin to an HTTPS origin without a trailing slash");
    }
    boolean sharedHost(String host){return publicOrigin!=null && publicOrigin.getRawAuthority().equalsIgnoreCase(host);}
    @Override protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain)throws ServletException,IOException {
        String host=req.getHeader("Host"),port=":"+req.getLocalPort();
        if(!("localhost"+port).equals(host)&&!("127.0.0.1"+port).equals(host)&&!sharedHost(host)){res.sendError(400);return;}
        if(sharedHost(host))req.setAttribute("fulcrum.publicOrigin",publicOrigin.toString());
        res.setHeader("Cache-Control","no-store");
        res.setHeader("X-Content-Type-Options","nosniff");
        res.setHeader("Referrer-Policy","same-origin");
        res.setHeader("Content-Security-Policy","default-src 'self'; script-src 'self'; style-src 'self' 'unsafe-inline'; img-src 'self'; frame-ancestors 'none'; base-uri 'none'; form-action 'self'");
        chain.doFilter(req,res);
    }
}
