package io.github.zkr8000.invoicehub.notification.application.port.in;

public interface DispatchUseCase {

  /** Sends the notifications that are due; returns how many were sent. */
  int dispatchDue();
}
