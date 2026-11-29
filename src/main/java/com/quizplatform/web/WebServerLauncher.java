package com.quizplatform.web;

import java.io.File;
import org.apache.catalina.Context;
import org.apache.catalina.LifecycleException;
import org.apache.catalina.WebResourceRoot;
import org.apache.catalina.connector.Connector;
import org.apache.catalina.startup.Tomcat;
import org.apache.catalina.webresources.DirResourceSet;
import org.apache.catalina.webresources.StandardRoot;

/**
 * Embedded Apache Tomcat 10.1 launcher for running QuizForge Web locally.
 * Mounts src/main/webapp and target/classes so Jakarta Servlets, Filters,
 * JSPs, JSTL, and classpath resources (application.properties) work seamlessly.
 *
 * The project also packages as a standard WAR (target/quizforge.war) for external Tomcat 10.1+.
 */
public class WebServerLauncher {

    private Tomcat tomcat;

    public int start(int port) throws LifecycleException {
        String webAppDir = new File("src/main/webapp").getAbsolutePath();
        String classesDir = new File("target/classes").getAbsolutePath();
        String tempBaseDir = new File(System.getProperty("java.io.tmpdir"), "quizforge-tomcat-" + port).getAbsolutePath();

        new File(tempBaseDir).mkdirs();

        tomcat = new Tomcat();
        tomcat.setBaseDir(tempBaseDir);

        Connector connector = new Connector();
        connector.setPort(port);
        connector.setProperty("URIEncoding", "UTF-8");
        tomcat.getService().addConnector(connector);
        tomcat.setConnector(connector);

        Context ctx = tomcat.addWebapp("", webAppDir);
        ctx.setParentClassLoader(WebServerLauncher.class.getClassLoader());

        WebResourceRoot resources = new StandardRoot(ctx);
        resources.addPreResources(new DirResourceSet(resources, "/WEB-INF/classes", classesDir, "/"));
        ctx.setResources(resources);

        tomcat.start();
        return tomcat.getConnector().getLocalPort();
    }

    public void await() {
        if (tomcat != null) {
            tomcat.getServer().await();
        }
    }

    public void stop() throws LifecycleException {
        if (tomcat != null) {
            tomcat.stop();
            tomcat.destroy();
        }
    }

    public static void main(String[] args) throws Exception {
        int port = 8080;
        String propPort = System.getProperty("server.port");
        String envPort = System.getenv("PORT");
        if (propPort != null && !propPort.isBlank()) {
            port = Integer.parseInt(propPort.trim());
        } else if (envPort != null && !envPort.isBlank()) {
            port = Integer.parseInt(envPort.trim());
        }

        WebServerLauncher launcher = new WebServerLauncher();
        int actualPort = launcher.start(port);
        System.out.println("============================================================");
        System.out.println("  QuizForge Web Server started on Apache Tomcat 10.1");
        System.out.println("  URL: http://localhost:" + actualPort + "/login");
        System.out.println("============================================================");
        launcher.await();
    }
}
