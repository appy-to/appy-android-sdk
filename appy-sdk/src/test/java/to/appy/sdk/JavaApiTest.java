package to.appy.sdk;

import org.junit.Test;
import java.util.function.Consumer;

import static org.junit.Assert.assertNotNull;

public class JavaApiTest {
    @Test public void consentIsCallableWithoutTheKotlinSingleton() {
        Consumer<Boolean> setter = Appy::setAdConsent;
        assertNotNull(setter);
    }
}
