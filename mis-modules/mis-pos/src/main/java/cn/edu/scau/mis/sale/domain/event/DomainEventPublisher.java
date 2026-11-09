package cn.edu.scau.mis.sale.domain.event;

public interface DomainEventPublisher {

    void publish(Object event);
}
