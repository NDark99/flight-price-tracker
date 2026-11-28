package pl.flighttracker.notifier;

import software.amazon.awssdk.services.sesv2.SesV2Client;

/** Wysylka przez Amazon SES. W trybie sandbox nadawca i odbiorca musza byc zweryfikowane (u nas to ten sam adres). */
public class SesMailSender implements MailSender {

    private final SesV2Client ses;
    private final String from;
    private final String to;

    public SesMailSender(SesV2Client ses, String from, String to) {
        this.ses = ses;
        this.from = from;
        this.to = to;
    }

    @Override
    public void send(Mail mail) {
        ses.sendEmail(b -> b
                .fromEmailAddress(from)
                .destination(d -> d.toAddresses(to))
                .content(c -> c.simple(m -> m
                        .subject(s -> s.data(mail.subject()).charset("UTF-8"))
                        .body(body -> body.text(t -> t.data(mail.body()).charset("UTF-8"))))));
    }
}
