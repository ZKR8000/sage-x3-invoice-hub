package io.github.zkr8000.invoicehub.messaging;

import io.github.zkr8000.invoicehub.contracts.EventEnvelope;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.json.JsonMapper;

/** Writes and reads event envelopes as JSON. */
public class EventSerializer {

  private final JsonMapper mapper;

  public EventSerializer(JsonMapper mapper) {
    this.mapper = mapper;
  }

  public String write(EventEnvelope<?> envelope) {
    return mapper.writeValueAsString(envelope);
  }

  public <T> EventEnvelope<T> read(String json, Class<T> payloadType) {
    JavaType type =
        mapper.getTypeFactory().constructParametricType(EventEnvelope.class, payloadType);
    return mapper.readValue(json, type);
  }
}
