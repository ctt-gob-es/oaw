package es.oaw.wcagem;

import java.util.Collections;
import java.util.List;

final class TestReportFactory {
    private TestReportFactory() {}

    static WcagEmReport minimalReport(List<Webpage> webpages, List<NoWebpage> noWebpages, List<AuditResult> auditResults) {
        WcagEmReport report = new WcagEmReport();
        Graph g = new Graph();

        StructuredSample ss = new StructuredSample();
        ss.setWebpage(webpages != null ? webpages : Collections.emptyList());
        ss.setNoWebpage(noWebpages != null ? noWebpages : Collections.emptyList());

        g.setStructuredSample(ss);
        g.setAuditResult(auditResults != null ? auditResults : Collections.emptyList());

        report.setGraph(Collections.singletonList(g));
        return report;
    }

    static Webpage webpage(String title, String source) {
        Webpage w = new Webpage();
        w.setTitle(title);
        w.setSource(source);
        return w;
    }
}
