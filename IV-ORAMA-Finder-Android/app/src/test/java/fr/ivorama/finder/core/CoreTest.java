package fr.ivorama.finder.core;
import org.junit.Test;
public class CoreTest {
    @Test public void models(){CoreChecks.models();}
    @Test public void evidence(){CoreChecks.evidence();}
    @Test public void signal(){CoreChecks.signal();}
    @Test public void limits(){CoreChecks.limits();}
    @Test public void history(){CoreChecks.history();}
    @Test public void stats(){CoreChecks.stats();}
    @Test public void range(){CoreChecks.range();}
    @Test public void priority(){CoreChecks.priority();}
    @Test public void favoriteNames(){CoreChecks.favoriteNames();}
    @Test public void directory(){CoreChecks.directory();}
    @Test public void identity(){CoreChecks.identity();}
    @Test public void systemMetadata(){CoreChecks.systemMetadata();}
    @Test public void displayLimit(){CoreChecks.displayLimit();}
    @Test public void proximityFeedback(){CoreChecks.proximityFeedback();}
    @Test public void associatedHistory(){CoreChecks.associatedHistory();}
    @Test public void favoriteHistory(){CoreChecks.favoriteHistory();}
    @Test public void csv()throws Exception{CoreChecks.csv();}
}
