package util;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.io.PrintWriter;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONObject;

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

    public void sendModelView(ModelView model, HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        for (Map.Entry<String, Object> entry : model.getData().entrySet()) {
            req.setAttribute(entry.getKey(), entry.getValue());
        }
        req.setAttribute("errors", model.getErrors());
        RequestDispatcher dispatch = req.getRequestDispatcher(model.getUrl());
        dispatch.forward(req, resp);
    }

    protected Object typage(String paramValue, String paramName, Class<?> paramType) throws Exception {
        if (paramValue == null || paramType == null || paramValue.trim().isEmpty()) {
            return null;
        }

        if (paramType == String.class) {
            return paramValue;
        } else if (paramType == int.class || paramType == Integer.class) {
            return Integer.parseInt(paramValue);
        } else if (paramType == double.class || paramType == Double.class) {
            return Double.parseDouble(paramValue);
        } else if (paramType == float.class || paramType == Float.class) {
            return Float.parseFloat(paramValue);
        } else if (paramType == long.class || paramType == Long.class) {
            return Long.parseLong(paramValue);
        } else if (paramType == boolean.class || paramType == Boolean.class) {
            return Boolean.parseBoolean(paramValue);
        }
        return null;
    }

    private boolean isComplexObject(Class<?> type) {
        return !type.isPrimitive() && !type.equals(String.class) && !type.equals(MySession.class) && !type.equals(FileUpload.class);
    }

    private Object createAndFillComplexObject(Class<?> type, String nameParam, HttpServletRequest req) throws Exception {
        Object paramObject = type.getDeclaredConstructor().newInstance();
        Field[] fields = type.getDeclaredFields();

        for (Field field : fields) {
            String fieldName = field.getName();
            String fieldValue = req.getParameter(nameParam + "." + fieldName);

            if (fieldValue != null && !fieldValue.trim().isEmpty()) {
                Validation.check(fieldValue, nameParam + "." + fieldName, field.getType());
                field.setAccessible(true);
                Object typedValue = typage(fieldValue, fieldName, field.getType());
                field.set(paramObject, typedValue);
            }
        }

        return paramObject;
    }

    public Object[] getAllParams(Method method, HttpServletRequest req) throws Exception {
        Parameter[] parametres = method.getParameters();
        Object[] params = new Object[parametres.length];

        for (int i = 0; i < parametres.length; i++) {
            String nameParam = parametres[i].isAnnotationPresent(util.Annotation.AnnotationParameter.class)
                ? parametres[i].getAnnotation(util.Annotation.AnnotationParameter.class).value()
                : parametres[i].getName();

            Class<?> typeParametre = parametres[i].getType();

            if (typeParametre.equals(MySession.class)) {
                params[i] = new MySession(req.getSession());
                continue;
            }

            if (typeParametre.equals(FileUpload.class)) {
                Part part = req.getPart(nameParam);
                if (part != null) {
                    FileUpload fileUpload = new FileUpload(part);
                    Validation.check(fileUpload, nameParam, FileUpload.class);
                    params[i] = fileUpload;
                } else {
                    params[i] = null;
                }
                continue;
            }

            if (isComplexObject(typeParametre)) {
                params[i] = createAndFillComplexObject(typeParametre, nameParam, req);
                continue;
            }

            String paramValue = req.getParameter(nameParam);
            if (paramValue != null && !paramValue.trim().isEmpty()) {
                Validation.check(paramValue, nameParam, typeParametre);
            }
            params[i] = typage(paramValue, nameParam, typeParametre);
        }

        return params;
    }

    public Object getValue(Mapping mapping, String methodeName, String className, HttpServletRequest req) throws Exception {
        Class<?> clas = Class.forName(className);
        Object obj = clas.newInstance();
        Method[] methods = clas.getMethods();

        for (Method method2 : methods) {
            if (method2.getName().equalsIgnoreCase(methodeName)) {
                method2.setAccessible(true);
                Object[] params = getAllParams(method2, req);
                return method2.invoke(obj, params);
            }
        }
        return null;
    }

    public String toJson(Object urlValue) {
        if (urlValue == null) {
            return "{}";
        }
        try {
            return new JSONObject(urlValue).toString();
        } catch (Exception e) {
            return "{\"error\": \"" + e.getMessage() + "\"}";
        }
    }

    public void executeUrl(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException, Exception {
        PrintWriter out = resp.getWriter();
        String requestURI = req.getRequestURI();
        String httpMethod = req.getMethod();
        String methodeName = "";
        Mapping mapping = urlMapping.get(requestURI);

        if (mapping == null) {
            resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
            resp.setContentType("text/html");
            out.println("<h1>404 Not Found</h1>");
            out.println("<p>The requested URL " + requestURI + " was not found on this server.</p>");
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
            resp.setStatus(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            out.println("<h1>405 Method Not Allowed</h1>");
            out.println("<p>The method " + httpMethod + " is not allowed for the requested URL.</p>");
            return;
        }

        Method targetMethod = null;
        for (Method method : clas.getMethods()) {
            if (method.getName().equalsIgnoreCase(methodeName)) {
                targetMethod = method;
                break;
            }
        }

        Object urlValue = getValue(mapping, methodeName, mapping.getClassName(), req);

        if (targetMethod != null && targetMethod.isAnnotationPresent(Annotation.RestAPI.class)) {
            resp.setContentType("application/json");
            out.println(toJson(urlValue));
        } else if (urlValue instanceof String) {
            resp.setContentType("text/html");
            out.println(urlValue);
        } else if (urlValue instanceof ModelView) {
            sendModelView((ModelView) urlValue, req, resp);
        } else {
            throw new IllegalArgumentException("Invalid return type: " + urlValue.getClass());
        }
    }

    protected void processRequest(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            resp.setContentType("text/html");
            executeUrl(req, resp);
        } catch (ValidationException e) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            ModelView modelView = new ModelView(req.getRequestURI());
            modelView.addError(e.getMessage());
            sendModelView(modelView, req, resp);
        } catch (Exception e) {
            PrintWriter out = resp.getWriter();
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            out.println("<h1>500 Internal Server Error</h1>");
            out.println("<p>An error occurred: " + e.getMessage() + "</p>");
        }
    }

    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        processRequest(req, resp);
    }

    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        processRequest(req, resp);
    }
}