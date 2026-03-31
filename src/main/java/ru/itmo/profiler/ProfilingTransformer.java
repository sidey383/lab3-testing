package ru.itmo.profiler;

import javassist.*;

import java.lang.instrument.ClassFileTransformer;
import java.security.ProtectionDomain;
import java.io.ByteArrayInputStream;

public class ProfilingTransformer implements ClassFileTransformer {

    public ProfilingTransformer() {
    }

    @Override
    public byte[] transform(ClassLoader loader, String className,
                            Class<?> classBeingRedefined,
                            ProtectionDomain protectionDomain,
                            byte[] classfileBuffer) {

        String normalizedClassName = className.replace('/', '.');

        // Проверяем, нужно ли профилировать этот класс
        if (!shouldProfile(normalizedClassName)) {
            return null;
        }

        try {
            ClassPool pool = ClassPool.getDefault();
            // Добавляем загрузчик классов для поиска классов
            if (loader != null) {
                pool.appendClassPath(new LoaderClassPath(loader));
            }

            CtClass ctClass = pool.makeClass(new ByteArrayInputStream(classfileBuffer));

            // Профилируем все методы класса
            CtMethod[] methods = ctClass.getDeclaredMethods();
            for (CtMethod method : methods) {
                if (!method.isEmpty() && !Modifier.isAbstract(method.getModifiers())) {
                    instrumentMethod(ctClass, method, normalizedClassName);
                }
            }

            return ctClass.toBytecode();
        } catch (Exception e) {
            System.err.println("Failed to instrument class: " + normalizedClassName);
            e.printStackTrace();
            return null;
        }
    }

    private boolean shouldProfile(String className) {
        // Не профилируем системные классы и сам профилировщик
        if (className.startsWith("java.") || className.startsWith("javax.") ||
                className.startsWith("sun.") || className.startsWith("jdk.") ||
                className.startsWith("ru.itmo.profilier")) {
            return false;
        }

        return true;
    }

    private void instrumentMethod(CtClass ctClass, CtMethod method, String className) throws CannotCompileException {
        String methodName = method.getName();
        String signature = method.getSignature();
        String fullMethodName = className + "#" + methodName + signature;

        // Создаем уникальное имя для переменной времени
        String startTimeVar = "__startTime_" + Math.abs(fullMethodName.hashCode());

        // Добавляем локальную переменную для начала времени
        method.addLocalVariable(startTimeVar, CtClass.longType);

        method.insertBefore(
                startTimeVar + " = System.nanoTime();"
        );

        method.insertAfter(
                "{" +
                        ProfilingData.class.getName() + ".recordMethodCall(\"" + fullMethodName + "\", System.nanoTime() - " + startTimeVar + ");" +
                        "}", true
        );
    }
}
