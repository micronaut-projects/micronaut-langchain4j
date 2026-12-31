import { MutableHttpRequest } from "java:io.micronaut.http";
import { ClientFilter, RequestFilter } from "java:io.micronaut.http.annotation";

@ClientFilter("/v1/**") // <1>
export class RequestSourceFilter {

    @RequestFilter
    addSource(request: MutableHttpRequest<any>): void {
        request.header("X-Request-Source", "my-service"); // <2>
    }
}
