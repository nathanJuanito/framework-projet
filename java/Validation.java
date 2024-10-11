package util;

public class Validation {
    public static void check(Object value, String paramName, Class<?> paramType) throws ValidationException {
        if (value == null || (value instanceof String && ((String) value).trim().isEmpty())) {
            throw new ValidationException("Parameter " + paramName + " cannot be null or empty");
        }

        if (paramType == String.class && value instanceof String) {
            return;
        } else if (paramType == int.class || paramType == Integer.class) {
            try {
                Integer.parseInt(value.toString());
            } catch (NumberFormatException e) {
                throw new ValidationException("Parameter " + paramName + " must be a valid integer");
            }
        } else if (paramType == double.class || paramType == Double.class) {
            try {
                Double.parseDouble(value.toString());
            } catch (NumberFormatException e) {
                throw new ValidationException("Parameter " + paramName + " must be a valid double");
            }
        } else if (paramType == float.class || paramType == Float.class) {
            try {
                Float.parseFloat(value.toString());
            } catch (NumberFormatException e) {
                throw new ValidationException("Parameter " + paramName + " must be a valid float");
            }
        } else if (paramType == long.class || paramType == Long.class) {
            try {
                Long.parseLong(value.toString());
            } catch (NumberFormatException e) {
                throw new ValidationException("Parameter " + paramName + " must be a valid long");
            }
        } else if (paramType == boolean.class || paramType == Boolean.class) {
            if (!value.toString().equalsIgnoreCase("true") && !value.toString().equalsIgnoreCase("false")) {
                throw new ValidationException("Parameter " + paramName + " must be a valid boolean");
            }
        } else if (paramType == FileUpload.class) {
            if (!(value instanceof FileUpload)) {
                throw new ValidationException("Parameter " + paramName + " must be a valid FileUpload");
            }
            FileUpload file = (FileUpload) value;
            if (file.getSize() <= 0) {
                throw new ValidationException("File " + paramName + " cannot be empty");
            }
        }
    }
}