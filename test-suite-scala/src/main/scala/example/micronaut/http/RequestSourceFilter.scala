package example.micronaut.http

import io.micronaut.http.MutableHttpRequest
import io.micronaut.http.annotation.{ClientFilter, RequestFilter}

@ClientFilter(Array("/v1/**")) // <1>
class RequestSourceFilter:

  @RequestFilter
  def addSource(request: MutableHttpRequest[?]): Unit =
    request.header("X-Request-Source", "my-service") // <2>
