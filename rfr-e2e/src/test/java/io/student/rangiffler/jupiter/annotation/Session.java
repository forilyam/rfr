package io.student.rangiffler.jupiter.annotation;

import io.student.rangiffler.jupiter.extension.SessionExtension;
import org.junit.jupiter.api.extension.ExtendWith;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
@ExtendWith(SessionExtension.class)
public @interface Session {
    boolean useStubs() default false;
}
