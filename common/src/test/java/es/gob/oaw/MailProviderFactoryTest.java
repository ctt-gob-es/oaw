package es.gob.oaw;

import static org.junit.Assert.assertEquals;

import org.junit.Test;
import es.gob.oaw.sim.MailSimProvider;
import es.gob.oaw.smtp.MailSmtpProvider;

/**
 * Clase para probar la Factoria de los servicios de envio de mail
 */
public class MailProviderFactoryTest {

    @Test
    public void getMailSmtpProvider() {
        final MailProvider provider = MailProviderFactory.getMailProvider("smtp");
        assertEquals(MailSmtpProvider.class, provider.getClass());
    }

    @Test
    public void getMailSimProvider() {
        final MailProvider provider = MailProviderFactory.getMailProvider("sim");
        assertEquals(MailSimProvider.class, provider.getClass());
    }

    @Test(expected = IllegalArgumentException.class)
    public void getInvalidMailProvider() {
        MailProviderFactory.getMailProvider("non_existing_provider");
    }

}