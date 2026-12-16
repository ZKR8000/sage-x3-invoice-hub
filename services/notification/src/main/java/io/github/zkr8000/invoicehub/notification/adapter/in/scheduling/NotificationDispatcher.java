package io.github.zkr8000.invoicehub.notification.adapter.in.scheduling;

import io.github.zkr8000.invoicehub.notification.application.port.in.DispatchUseCase;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
class NotificationDispatcher {

  private final DispatchUseCase dispatch;

  NotificationDispatcher(DispatchUseCase dispatch) {
    this.dispatch = dispatch;
  }

  @Scheduled(fixedDelayString = "${invoicehub.notification.dispatch-interval:PT5S}")
  void dispatch() {
    dispatch.dispatchDue();
  }
}
