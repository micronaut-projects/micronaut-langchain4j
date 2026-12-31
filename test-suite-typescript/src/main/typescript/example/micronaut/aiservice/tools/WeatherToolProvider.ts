import { ToolSpecification } from "java:dev.langchain4j.agent.tool";
import { ToolProvider, ToolProviderRequest, ToolProviderResult } from "java:dev.langchain4j.service.tool";
import { Named, Singleton } from "java:jakarta.inject";

@Singleton
@Named("weather") // <1>
export class WeatherToolProvider implements ToolProvider.Required {

    private readonly forecast = ToolSpecification.builder()
        .name("forecast")
        .description("Returns the weather forecast")
        .build();

    provideTools(request: ToolProviderRequest): ToolProviderResult { // <2>
        return ToolProviderResult.builder()
            .add(this.forecast, (toolRequest, memoryId) => "sunny")
            .build();
    }
}
