package util;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.io.PrintWriter;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FrontController extends HttpServlet {
    private List<Class<?>> listeController;
    private HashMap<String, Mapping> urlMapping = new HashMap<>();

    public void init(ServletConfig conf) throws ServletException {
        super.init(conf);
        String packages = this.getInitParameter("package");
        ServletContext context = getServletContext();
        listeController = Util.allMappingUrls(packages, util.Annotation.AnnotationController.class, context);
        urlMapping = Util.getUrlMapping(listeController);
    }

    public void sendModelView(ModelView model, HttpServletRequest req, HttpServletResponse rep) throws ServletException, IOException {
        for (Map.Entry<String, Object> entry : model.getData().entrySet()) {
            req.setAttribute(entry.getKey(), entry.getValue());
        }
        RequestDispatcher dispatch = req.getRequestDispatcher(model.getUrl());
        dispatch.forward(req, rep);
    }

    public Object getValue(Mapping mapping, String methodeName, String className, HttpServletRequest req) throws Exception {
        Class<?> clas = Class.forName(className);
        Object obj = clas.newInstance();
        Method[] methods = clas.getMethods();

        for (Method method2 : methods) {
            if (method2.getName().equalsIgnoreCase(methodeName)) {
                method2.setAccessible(true);
                return method2.invoke(obj);
            }
        }
        return null;
    }

    public void executeUrl(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException, Exception {
        PrintWriter out = resp.getWriter();
        String requestURI = req.getRequestURI();
        String httpMethod = req.getMethod();
        String methodeName = "";
        Mapping mapping = urlMapping.get(requestURI);

        if (mapping == null) {
            out.println("404 Not Found: The requested URL was not found on this server.");
            return;
        }

        Class<?> clas = Class.forName(mapping.getClassName());
        boolean verbFound = false;

        for (VerbAction verbAction : mapping.getVerbActions()) {
            if (verbAction.getHttpMethod().equalsIgnoreCase(req.getMethod())) {
                verbFound = true;
                methodeName = verbAction.getMethodName();
                break;
            }
        }

        if (!verbFound) {
            throw new Exception("HTTP 405 Method Not Allowed");
        }

        Object urlValue = getValue(mapping, methodeName, mapping.getClassName(), req);

        if (urlValue instanceof String) {
            resp.setContentType("text/html");
            out.println(urlValue);
        } else if (urlValue instanceof ModelView) {
            sendModelView((ModelView) url Опрошенные Value, req, resp);
        } else {
            throw new IllegalArgumentException("Invalid return type: " + urlValue.getClass());
        }
    }

    protected void processRequest(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            resp.setContentType("text/html");
            executeUrl(req, resp);
        } catch (Exception e) {
            PrintWriter out = resp.getWriter();
            out.println("Error: " + e.getMessage());
            // e.printStackTrace(out); // Simplifié pour afficher un message clair
        }
    }

    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        processRequest(req, resp);
    }

    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        processRequest(req, resp);
    }
}