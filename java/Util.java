package util;

import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Set;
import jakarta.servlet.*;

public class Util {
    public static List<Class<?>> listeController;

    public static HashMap<String, Mapping> getUrlMapping(List<Class<?>> listeController) {
        HashMap<String, Mapping> result = new HashMap<>();
        for (Class<?> class1 : listeController) {
            Method[] methodes = class1.getDeclaredMethods();
            for (Method method : methodes) {
                if (method.isAnnotationPresent(util.Annotation.URL.class)) {
                    String url = method.getAnnotation(util.Annotation.URL.class).value();
                    VerbAction verbAction = new VerbAction();
                    verbAction.setMethodName(method.getName());

                    if (method.isAnnotationPresent(util.Verb.POST.class)) {
                        verbAction.setHttpMethod("POST");
                    } else if (method.isAnnotationPresent(util.Verb.GET.class)) {
                        verbAction.setHttpMethod("GET");
                    } else {
                        verbAction.setHttpMethod("GET"); // Par défaut, GET si aucune annotation
                    }

                    if (!result.containsKey(url)) {
                        Mapping mapping = new Mapping(class1.getName(), new ArrayList<>());
                        mapping.getVerbActions().add(verbAction);
                        result.put(url, mapping);
                    } else {
                        Mapping exisMapping = result.get(url);
                        exisMapping.getVerbActions().add(verbAction);
                    }
                }
            }
        }
        return result;
    }

    public static List<Class<?>> allMappingUrls(String packageNames, Class<? extends Annotation> annotationClass, ServletContext context) {
        listeController = new ArrayList<>();

        String[] packages = packageNames.split(",");

        for (String packageName : packages) {
            packageName = packageName.trim();

            String path = "/WEB-INF/classes/" + packageName.replace('.', '/');

            Set<String> classNames = context.getResourcePaths(path);
            if (classNames != null) {
                for (String className : classNames) {
                    if (className.endsWith(".class")) {
                        String fullClassName = packageName + "." + className.substring(path.length() + 1, className.length() - 6).replace('/', '.');
                        try {
                            Class<?> clazz = Class.forName(fullClassName);
                            Annotation annotation = clazz.getAnnotation(annotationClass);
                            if (annotation instanceof AnnotationController) {
                                listeController.add(clazz);
                            }
                        } catch (Exception e) {
                            System.out.println("Erreur lors de la récupération de la classe : " + e);
                        }
                    }
                }
            } else {
                System.out.println("Aucune classe trouvée dans le package : " + packageName);
            }
        }
        return listeController;
    }
}