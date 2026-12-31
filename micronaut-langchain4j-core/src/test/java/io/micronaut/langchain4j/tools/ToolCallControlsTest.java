package io.micronaut.langchain4j.tools;

import dev.langchain4j.agent.tool.CompensateFor;
import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.agent.tool.ToolExecutionRequest;
import dev.langchain4j.agent.tool.ToolHint;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.ToolExecutionResultMessage;
import dev.langchain4j.guardrail.ToolInputGuardrail;
import dev.langchain4j.guardrail.ToolInputGuardrailRequest;
import dev.langchain4j.guardrail.ToolInputGuardrailResult;
import dev.langchain4j.guardrail.ToolOutputGuardrail;
import dev.langchain4j.guardrail.ToolOutputGuardrailRequest;
import dev.langchain4j.guardrail.ToolOutputGuardrailResult;
import dev.langchain4j.invocation.InvocationContext;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.observability.api.event.ToolCallDecidedEvent;
import dev.langchain4j.observability.api.event.ToolInputGuardrailExecutedEvent;
import dev.langchain4j.observability.api.event.ToolOutputGuardrailExecutedEvent;
import dev.langchain4j.service.IllegalConfigurationException;
import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.Result;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.guardrail.ToolInputGuardrails;
import dev.langchain4j.service.guardrail.ToolOutputGuardrails;
import dev.langchain4j.service.tool.AiServiceTool;
import dev.langchain4j.service.tool.ToolExecution;
import dev.langchain4j.service.tool.ToolExecutionResult;
import dev.langchain4j.service.tool.policy.ToolApprovalRequest;
import dev.langchain4j.service.tool.policy.ToolApprovalResponse;
import dev.langchain4j.service.tool.policy.ToolCallApprover;
import dev.langchain4j.service.tool.policy.ToolCallApproverDecision;
import dev.langchain4j.service.tool.policy.ToolCallPolicy;
import dev.langchain4j.service.tool.policy.ToolCallPolicyDecision;
import io.micronaut.context.ApplicationContext;
import io.micronaut.context.annotation.Factory;
import io.micronaut.context.annotation.Prototype;
import io.micronaut.context.annotation.Requires;
import io.micronaut.context.exceptions.BeanContextException;
import io.micronaut.langchain4j.annotation.AiService;
import io.micronaut.langchain4j.utils.GuardrailUtils;
import io.micronaut.runtime.event.annotation.EventListener;
import jakarta.inject.Named;
import jakarta.inject.Singleton;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutionException;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The guardrails, the approval, the policies and the compensating actions of the {@link Tool} methods of beans.
 */
class ToolCallControlsTest {

    static final String SPEC_NAME = "ToolCallControlsTest";

    private ApplicationContext context;

    @BeforeEach
    void start() {
        context = run("none");
    }

    @AfterEach
    void stop() {
        context.close();
    }

    private static ApplicationContext run(String rules) {
        return ApplicationContext.run(Map.of(
            "spec.name", SPEC_NAME,
            "rules", rules,
            "langchain4j.ai-services.trips.compensate-on-tool-errors", "true"));
    }

    private static Bank bank(ApplicationContext context, String... calls) {
        ScriptedModel model = context.getBean(ScriptedModel.class);
        for (int i = 0; i < calls.length; i += 2) {
            model.calls.add(ToolExecutionRequest.builder().id("" + i).name(calls[i]).arguments(calls[i + 1]).build());
        }
        return context.getBean(Bank.class);
    }

    @Test
    void guardrailsOfTheClassAndOfTheMethodAreBeans() {
        Files files = context.getBean(Files.class);
        ScriptedModel model = context.getBean(ScriptedModel.class);
        model.calls.add(ToolExecutionRequest.builder().id("1").name("read").arguments("{\"path\":\"a.txt\"}").build());

        // the input guardrails run from the class to the method, the output ones from the method to the class
        assertEquals("read a.txt [method] [class]", files.chat("Read it"));
        Recorder recorder = context.getBean(Recorder.class);
        assertEquals(List.of("audit read", "input", "path read", "input", "output", "output"), recorder.events);
    }

    @Test
    void aGuardrailStopsTheToolCall() {
        Files files = context.getBean(Files.class);
        ScriptedModel model = context.getBean(ScriptedModel.class);
        model.calls.add(ToolExecutionRequest.builder().id("1").name("read").arguments("{\"path\":\"/etc/passwd\"}").build());

        assertTrue(files.chat("Read it").contains("forbidden path"));
        assertEquals(List.of(), context.getBean(FileTools.class).read);
    }

    @Test
    void aGuardrailOfAnOverriddenMethodApplies() {
        Files files = context.getBean(Files.class);
        ScriptedModel model = context.getBean(ScriptedModel.class);
        model.calls.add(ToolExecutionRequest.builder().id("1").name("delete").arguments("{\"path\":\"/etc/passwd\"}").build());

        assertTrue(files.chat("Delete it").contains("forbidden path"));
        assertEquals(List.of(), context.getBean(FileTools.class).read);
    }

    @Test
    void aToolThatRequiresApprovalSuspendsTheService() {
        Bank bank = bank(context, "transfer", "{\"amount\":100}");

        Result<String> suspended = bank.chat("1", "Transfer 100");
        ToolApprovalRequest request = suspended.toolApprovalRequest();
        assertNotNull(request);
        assertEquals("transfer", request.pendingToolCalls().getFirst().toolName());
        assertEquals(List.of(), context.getBean(BankTools.class).calls);

        Result<String> resumed = bank.resume("1", request.approveAll());
        assertNull(resumed.toolApprovalRequest());
        assertEquals("transferred 100", resumed.content());
        assertEquals(List.of("transfer 100"), context.getBean(BankTools.class).calls);
    }

    @Test
    void thePolicyAndTheApproverAreBeans() {
        try (ApplicationContext context = run("default")) {
            Bank bank = bank(context, "transfer", "{\"amount\":10}", "balance", "{}");
            // the approver approves the small transfer, the policy denies the balance
            assertEquals("no balance", bank.chat("1", "Transfer 10").content());
            assertEquals(List.of("transfer 10"), context.getBean(BankTools.class).calls);
            assertTrue(context.getBean(Recorder.class).events.contains("decided transfer"));
        }
    }

    @Test
    void theHintsOfAToolReachThePolicy() {
        try (ApplicationContext context = run("side-effects")) {
            // the balance only reads, the deposit has no hints
            assertEquals("42", bank(context, "balance", "{}").chat("1", "Balance?").content());
            context.getBean(ScriptedModel.class).calls.clear();
            assertNotNull(bank(context, "deposit", "{}").chat("2", "Deposit").toolApprovalRequest());
        }
    }

    @Test
    void theHintsAreReadFromTheAnnotation() {
        Map<String, Set<ToolHint>> hints = context.getBean(ToolRegistry.class).getAiServiceTools(Set.of(BankTools.class)).stream()
            .collect(Collectors.toMap(tool -> tool.toolSpecification().name(), AiServiceTool::hints));
        // a read-only tool is not destructive either
        assertEquals(Set.of(ToolHint.READ_ONLY, ToolHint.NON_DESTRUCTIVE, ToolHint.CLOSED_WORLD), hints.get("balance"));
        assertEquals(Set.of(), hints.get("deposit"));
    }

    @Test
    void aPolicyNamedAfterAnotherServiceDoesNotApply() {
        try (ApplicationContext context = run("other")) {
            assertEquals("42", bank(context, "balance", "{}").chat("1", "Balance?").content());
        }
    }

    @Test
    void ambiguousPoliciesAreAnError() {
        try (ApplicationContext context = run("ambiguous")) {
            Bank bank = context.getBean(Bank.class);
            assertThrows(BeanContextException.class, () -> bank.chat("1", "Balance?"));
        }
    }

    @Test
    void theSuccessfulToolsAreCompensatedWhenAToolFails() {
        Trips trips = context.getBean(Trips.class);
        ScriptedModel model = context.getBean(ScriptedModel.class);
        model.calls.add(ToolExecutionRequest.builder().id("1").name("bookFlight").arguments("{\"flight\":\"LX1\"}").build());
        model.calls.add(ToolExecutionRequest.builder().id("2").name("bookHotel").arguments("{\"hotel\":\"Ritz\"}").build());
        model.calls.add(ToolExecutionRequest.builder().id("3").name("pay").arguments("{}").build());

        trips.book("Book it");
        List<String> events = context.getBean(TripTools.class).events;
        assertTrue(events.containsAll(List.of("flight LX1", "hotel Ritz", "cancel flight LX1", "cancel hotel booked Ritz")), events::toString);
    }

    @Test
    void aPrototypeCompensatesWithTheInstanceOfItsTool() {
        AiServiceTool tool = context.getBean(ToolRegistry.class).getAiServiceTools(Set.of(StatefulTools.class)).getFirst();
        ToolExecutionRequest request = ToolExecutionRequest.builder().id("1").name("reserve").arguments("{}").build();
        InvocationContext invocation = InvocationContext.builder().build();
        ToolExecutionResult result = tool.toolExecutor().executeWithContext(request, invocation);
        tool.compensatingAction().compensate(ToolExecution.builder()
            .request(request).result(result).invocationContext(invocation).build()).toCompletableFuture().join();
        assertEquals(List.of("released 42"), context.getBean(Recorder.class).events);
    }

    @Test
    void severalCompensatingActionsOfAToolAreAnError() {
        ToolRegistry registry = context.getBean(ToolRegistry.class);
        IllegalConfigurationException error = assertThrows(IllegalConfigurationException.class,
            () -> registry.getAiServiceTools(Set.of(AmbiguousTools.class)));
        assertTrue(error.getMessage().contains("undoOne") && error.getMessage().contains("undoTwo"), error::getMessage);
    }

    @Test
    void theFailureOfACompensatingActionIsReported() {
        IllegalStateException thrown = assertInstanceOf(IllegalStateException.class, compensationFailure("fail", "{}"));
        assertEquals("not undone", thrown.getMessage());
        IllegalStateException future = assertInstanceOf(IllegalStateException.class, compensationFailure("failLater", "{}"));
        assertEquals("not undone later", future.getMessage());
        assertNotNull(compensationFailure("count", "{\"amount\":\"many\"}"));
    }

    @Test
    void aCompensatingActionWithOtherParametersIsIgnored() {
        assertNull(failingTool("mismatch").compensatingAction());
    }

    private AiServiceTool failingTool(String name) {
        return context.getBean(ToolRegistry.class).getAiServiceTools(Set.of(FailingCompensations.class)).stream()
            .filter(tool -> tool.toolSpecification().name().equals(name))
            .findFirst().orElseThrow();
    }

    private Throwable compensationFailure(String name, String arguments) {
        CompletableFuture<?> compensation = failingTool(name).compensatingAction().compensate(ToolExecution.builder()
            .request(ToolExecutionRequest.builder().id("1").name(name).arguments(arguments).build())
            .result(ToolExecutionResult.builder().resultText("done").build())
            .invocationContext(InvocationContext.builder().build())
            .build()).toCompletableFuture();
        return assertThrows(ExecutionException.class, compensation::get).getCause();
    }

    @Test
    void aGuardrailThatIsNotABeanNeedsANoArgumentConstructor() {
        IllegalStateException error = assertThrows(IllegalStateException.class,
            () -> GuardrailUtils.resolve(context, UnresolvableGuardrail.class));
        assertTrue(error.getMessage().contains(UnresolvableGuardrail.class.getName()), error::getMessage);
    }

    record UnresolvableGuardrail(String name) implements ToolInputGuardrail {
        @Override
        public ToolInputGuardrailResult validate(ToolInputGuardrailRequest request) {
            return success();
        }
    }

    @Singleton
    @Requires(property = "spec.name", value = SPEC_NAME)
    static class FailingCompensations {
        @Tool
        void fail() {
        }

        @CompensateFor("fail")
        void undoFail() {
            throw new IllegalStateException("not undone");
        }

        @Tool
        void failLater() {
        }

        @CompensateFor("failLater")
        CompletableFuture<Void> undoFailLater() {
            return CompletableFuture.failedFuture(new IllegalStateException("not undone later"));
        }

        @Tool
        void count(int amount) {
        }

        @CompensateFor("count")
        void undoCount(int amount) {
        }

        @Tool
        void mismatch(int amount) {
        }

        @CompensateFor("mismatch")
        void undoMismatch(String other) {
        }
    }

    @Requires(property = "spec.name", value = SPEC_NAME)
    @AiService(tools = FileTools.class)
    interface Files {
        String chat(String message);
    }

    @Requires(property = "spec.name", value = SPEC_NAME)
    @AiService(named = "bank", tools = BankTools.class)
    interface Bank {
        Result<String> chat(@MemoryId String memoryId, @UserMessage String message);

        Result<String> resume(@MemoryId String memoryId, ToolApprovalResponse response);
    }

    @Requires(property = "spec.name", value = SPEC_NAME)
    @AiService(named = "trips", tools = TripTools.class)
    interface Trips {
        String book(String message);
    }

    interface Deletes {
        @ToolInputGuardrails(PathGuardrail.class)
        String delete(String path);
    }

    @Singleton
    @Requires(property = "spec.name", value = SPEC_NAME)
    @ToolInputGuardrails(AuditGuardrail.class)
    @ToolOutputGuardrails(ClassOutputGuardrail.class)
    static class FileTools implements Deletes {
        final List<String> read = new CopyOnWriteArrayList<>();

        @Tool(description = "Reads a file")
        @ToolInputGuardrails({AuditGuardrail.class, PathGuardrail.class})
        @ToolOutputGuardrails(MethodOutputGuardrail.class)
        String read(String path) {
            read.add(path);
            return "read " + path;
        }

        @Tool("Deletes a file")
        @Override
        public String delete(String path) {
            read.add(path);
            return "deleted " + path;
        }
    }

    @Singleton
    @Requires(property = "spec.name", value = SPEC_NAME)
    static class BankTools {
        final List<String> calls = new CopyOnWriteArrayList<>();

        @Tool(value = "Transfers money", requiresApproval = true)
        String transfer(int amount) {
            calls.add("transfer " + amount);
            return "transferred " + amount;
        }

        @Tool("Deposits money")
        String deposit() {
            return "deposited";
        }

        @Tool(value = "Returns the balance", hints = {ToolHint.READ_ONLY, ToolHint.CLOSED_WORLD})
        String balance() {
            return "42";
        }
    }

    @Singleton
    @Requires(property = "spec.name", value = SPEC_NAME)
    static class TripTools {
        final List<String> events = new CopyOnWriteArrayList<>();

        @Tool("Books a flight")
        String bookFlight(String flight) {
            events.add("flight " + flight);
            return "booked " + flight;
        }

        @CompensateFor("bookFlight")
        void cancelFlight(String flight) {
            events.add("cancel flight " + flight);
        }

        @Tool("Books a hotel")
        String bookHotel(String hotel) {
            events.add("hotel " + hotel);
            return "booked " + hotel;
        }

        @CompensateFor("bookHotel")
        void cancelHotel(ToolExecution execution) {
            events.add("cancel hotel " + execution.result());
        }

        @Tool("Pays")
        String pay() {
            throw new IllegalStateException("declined");
        }
    }

    @Prototype
    @Requires(property = "spec.name", value = SPEC_NAME)
    static class StatefulTools {
        private final Recorder recorder;
        private String reservation = "nothing";

        StatefulTools(Recorder recorder) {
            this.recorder = recorder;
        }

        @Tool
        void reserve() {
            reservation = "42";
        }

        @CompensateFor("reserve")
        void release() {
            recorder.events.add("released " + reservation);
        }
    }

    @Singleton
    @Requires(property = "spec.name", value = SPEC_NAME)
    static class AmbiguousTools {
        @Tool
        void act() {
        }

        @CompensateFor("act")
        void undoOne() {
        }

        @CompensateFor("act")
        void undoTwo() {
        }
    }

    @Singleton
    @Requires(property = "spec.name", value = SPEC_NAME)
    record AuditGuardrail(Recorder recorder) implements ToolInputGuardrail {
        @Override
        public ToolInputGuardrailResult validate(ToolInputGuardrailRequest request) {
            recorder.events.add("audit " + request.toolName());
            return success();
        }
    }

    @Singleton
    @Requires(property = "spec.name", value = SPEC_NAME)
    record PathGuardrail(Recorder recorder) implements ToolInputGuardrail {
        @Override
        public ToolInputGuardrailResult validate(ToolInputGuardrailRequest request) {
            recorder.events.add("path " + request.toolName());
            return request.toolArguments().contains("/etc") ? failure("forbidden path") : success();
        }
    }

    static class MethodOutputGuardrail implements ToolOutputGuardrail {
        @Override
        public ToolOutputGuardrailResult validate(ToolOutputGuardrailRequest request) {
            return successWith(request.text() + " [method]");
        }
    }

    static class ClassOutputGuardrail implements ToolOutputGuardrail {
        @Override
        public ToolOutputGuardrailResult validate(ToolOutputGuardrailRequest request) {
            return successWith(request.text() + " [class]");
        }
    }

    @Singleton
    @Requires(property = "spec.name", value = SPEC_NAME)
    static class Recorder {
        final List<String> events = new CopyOnWriteArrayList<>();

        @EventListener
        void onInput(ToolInputGuardrailExecutedEvent event) {
            events.add("input");
        }

        @EventListener
        void onOutput(ToolOutputGuardrailExecutedEvent event) {
            events.add("output");
        }

        @EventListener
        void onDecided(ToolCallDecidedEvent event) {
            events.add("decided " + event.toolExecutionRequest().name());
        }
    }

    @Factory
    @Requires(property = "spec.name", value = SPEC_NAME)
    static class Rules {
        @Singleton
        @Requires(property = "rules", value = "default")
        ToolCallPolicy denyBalance() {
            return ToolCallPolicy.forEachToolCall((call, request) -> call.toolName().equals("balance")
                ? ToolCallPolicyDecision.deny("no balance") : ToolCallPolicyDecision.allow());
        }

        @Singleton
        @Named("bank")
        @Requires(property = "rules", value = "default")
        ToolCallApprover smallTransfers() {
            return ToolCallApprover.forEachToolCall((call, request) ->
                call.toolArgumentsAsMap().get("amount") instanceof Number amount && amount.intValue() <= 50
                    ? ToolCallApproverDecision.approve() : ToolCallApproverDecision.escalate());
        }

        @Singleton
        @Requires(property = "rules", value = "side-effects")
        ToolCallPolicy sideEffects() {
            return ToolCallPolicy.requireApprovalForSideEffects();
        }

        @Singleton
        @Named("someone-else")
        @Requires(property = "rules", value = "other")
        ToolCallPolicy other() {
            return ToolCallPolicy.forEachToolCall((call, request) -> ToolCallPolicyDecision.deny("denied"));
        }

        @Singleton
        @Requires(property = "rules", value = "ambiguous")
        ToolCallPolicy first() {
            return ToolCallPolicy.requireApprovalForAll();
        }

        @Singleton
        @Requires(property = "rules", value = "ambiguous")
        ToolCallPolicy second() {
            return ToolCallPolicy.requireApprovalForAll();
        }
    }

    /**
     * Asks for the configured tool calls, then answers with the last tool result.
     */
    @Singleton
    @Requires(property = "spec.name", value = SPEC_NAME)
    static class ScriptedModel implements ChatModel {
        final List<ToolExecutionRequest> calls = new CopyOnWriteArrayList<>();

        @Override
        public ChatResponse doChat(ChatRequest request) {
            ChatMessage last = request.messages().getLast();
            if (last instanceof ToolExecutionResultMessage result) {
                return ChatResponse.builder().aiMessage(AiMessage.from(result.text())).build();
            }
            return ChatResponse.builder().aiMessage(AiMessage.from(List.copyOf(calls))).build();
        }
    }
}
