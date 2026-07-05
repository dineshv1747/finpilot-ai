package com.finpilot.ai;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class ToolRegistry {

    private final Map<String, Tool> toolsByName;

    public ToolRegistry(List<Tool> tools) {
        this.toolsByName = tools.stream().collect(Collectors.toMap(Tool::name, Function.identity()));
    }

    public List<ToolDefinition> definitions() {
        return toolsByName.values().stream()
                .map(tool -> new ToolDefinition(tool.name(), tool.description(), tool.parametersSchema()))
                .toList();
    }

    public Object execute(Long userId, String name, Map<String, Object> arguments) {
        Tool tool = toolsByName.get(name);
        if (tool == null) {
            throw new IllegalArgumentException("Unknown tool: " + name);
        }
        return tool.execute(userId, arguments);
    }
}
