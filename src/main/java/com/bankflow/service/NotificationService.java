package com.bankflow.service;
import com.bankflow.model.*;import com.bankflow.repo.*;import org.springframework.stereotype.Service;import org.springframework.transaction.event.*;import org.springframework.context.event.EventListener;import org.springframework.context.ApplicationEventPublisher;import org.springframework.transaction.annotation.Propagation;import org.springframework.transaction.annotation.Transactional;
@Service public class NotificationService {private final NotificationRepository repo;private final UserRepository users;private final ApplicationEventPublisher publisher;public NotificationService(NotificationRepository repo,UserRepository users,ApplicationEventPublisher publisher){this.repo=repo;this.users=users;this.publisher=publisher;}
public record NotificationEvent(Long userId,String message){}
public void schedule(Long userId,String message){publisher.publishEvent(new NotificationEvent(userId,message));}
@TransactionalEventListener(phase=TransactionPhase.AFTER_COMMIT) @Transactional(propagation=Propagation.REQUIRES_NEW) public void onCommit(NotificationEvent event){users.findById(event.userId()).ifPresent(u->{BankNotification n=new BankNotification();n.user=u;n.message=event.message();repo.save(n);});}
}
