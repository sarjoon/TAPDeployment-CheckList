package com.uob.tap;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.net.URI;
@Component
public class LocalBrowserGuard extends OncePerRequestFilter {
 protected void doFilterInternal(HttpServletRequest request,HttpServletResponse response,FilterChain chain)throws ServletException,IOException{
  response.setHeader("X-Content-Type-Options","nosniff");
  response.setHeader("X-Frame-Options","DENY");
  response.setHeader("Referrer-Policy","same-origin");
  if(request.getRequestURI().startsWith("/api/")){
   response.setHeader("Cache-Control","no-store");
   String origin=request.getHeader("Origin");
   if(origin!=null&&!originMatches(origin,request)){
    response.setStatus(403);response.setContentType("application/json");response.getWriter().write("{\"detail\":\"Cross-origin requests are not allowed.\"}");return;
   }
  }
  chain.doFilter(request,response);
 }
 private boolean originMatches(String origin,HttpServletRequest r){
  try{var u=URI.create(origin);int port=u.getPort()<0?("https".equals(u.getScheme())?443:80):u.getPort();
   return r.getScheme().equals(u.getScheme())&&r.getServerName().equalsIgnoreCase(u.getHost())&&r.getServerPort()==port;
  }catch(Exception e){return false;}
 }
}
