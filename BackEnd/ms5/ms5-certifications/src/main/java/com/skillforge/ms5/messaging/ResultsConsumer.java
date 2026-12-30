package com.skillforge.ms5.messaging;
import com.skillforge.ms5.api.ApiDtos.AssessmentValidated;import com.skillforge.ms5.domain.*;import com.skillforge.ms5.repository.*;import org.slf4j.*;import org.springframework.amqp.rabbit.annotation.RabbitListener;import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;import org.springframework.stereotype.Component;import org.springframework.transaction.annotation.Transactional;
@Component @ConditionalOnProperty(name="app.messaging.consumer-enabled",havingValue="true")
public class ResultsConsumer{
 private static final Logger log=LoggerFactory.getLogger(ResultsConsumer.class);private final ProcessedEventRepository processed;private final AssessmentSnapshotRepository snapshots;
 public ResultsConsumer(ProcessedEventRepository p,AssessmentSnapshotRepository s){processed=p;snapshots=s;}
 @RabbitListener(queues="${app.messaging.results-queue}") @Transactional public void consume(AssessmentValidated event){if(event==null||event.eventId()==null||event.tentativeId()==null||event.userId()==null)throw new IllegalArgumentException("AssessmentValidated incomplet: eventId, tentativeId et userId sont requis");if(processed.existsById(event.eventId())){log.info("Événement déjà traité: {}",event.eventId());return;}snapshots.save(new AssessmentSnapshot(event.tentativeId(),event.userId(),event.eventId(),true));processed.save(new ProcessedEvent(event.eventId(),"AssessmentValidated"));log.info("Résultat MS4 intégré: {}",event.tentativeId());}
}
