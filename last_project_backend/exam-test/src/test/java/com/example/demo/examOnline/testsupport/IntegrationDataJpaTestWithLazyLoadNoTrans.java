package com.example.demo.examOnline.testsupport;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

/**
 * Giống {@link IntegrationDataJpaTest} và bật {@code enable_lazy_load_no_trans} cho test cần lazy ngoài transaction.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@DataJpaTest(properties = {
    "spring.datasource.url=jdbc:mysql://localhost:3306/online_exam_platform?useSSL=false&serverTimezone=Asia/Ho_Chi_Minh&allowPublicKeyRetrieval=true",
    "spring.datasource.username=root",
    "spring.datasource.password=dnp220598",
    "spring.jpa.properties.hibernate.enable_lazy_load_no_trans=true",
    "spring.jpa.show-sql=false",
    "spring.cache.type=none",
    "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration,"
        + "org.springframework.boot.autoconfigure.data.redis.RedisRepositoriesAutoConfiguration"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
public @interface IntegrationDataJpaTestWithLazyLoadNoTrans {
}
