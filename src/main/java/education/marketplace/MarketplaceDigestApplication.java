package education.marketplace;

import education.marketplace.config.DigestConfiguration;
import education.marketplace.infrai.InfraiCronClient;
import education.marketplace.service.WeeklyDigestService;
import education.marketplace.web.DigestController;

public final class MarketplaceDigestApplication {
    public static void main(String[] args) throws Exception {
        String command = args.length == 0 ? "demo" : args[0];
        WeeklyDigestService digestService = new WeeklyDigestService();

        if (command.equals("demo")) {
            System.out.println(digestService.prepare(DigestController.sampleSnapshot()).toJson());
            return;
        }

        DigestConfiguration config = DigestConfiguration.fromEnvironment();
        if (command.equals("serve")) {
            new DigestController(digestService).listen(config.port());
            System.out.println("Weekly digest endpoint listening on port " + config.port());
            return;
        }
        if (command.equals("schedule")) {
            InfraiCronClient infrai = InfraiCronClient.fromEnvironment(config.requestTimeout());
            String jobId = infrai.create(config.cronExpression(), config.publicDigestUrl());
            System.out.println("Scheduled weekly digest job: " + jobId);
            return;
        }
        throw new IllegalArgumentException("Expected demo, serve, or schedule");
    }
}
