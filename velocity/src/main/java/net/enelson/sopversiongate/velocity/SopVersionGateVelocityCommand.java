package net.enelson.sopversiongate.velocity;

import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.command.SimpleCommand;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class SopVersionGateVelocityCommand implements SimpleCommand {
    private final SopVersionGateVelocity plugin;

    public SopVersionGateVelocityCommand(SopVersionGateVelocity plugin) {
        this.plugin = plugin;
    }

    @Override
    public void execute(Invocation invocation) {
        CommandSource source = invocation.source();
        String[] args = invocation.arguments();

        if (!source.hasPermission("sopversiongate.admin")) {
            source.sendMessage(this.plugin.color("&cNo permission."));
            return;
        }

        if (args.length == 1 && "reload".equalsIgnoreCase(args[0])) {
            this.plugin.reload();
            source.sendMessage(this.plugin.color("&aSopVersionGateVelocity reloaded."));
            return;
        }

        source.sendMessage(this.plugin.color("&e/sopversiongate reload"));
    }

    @Override
    public List<String> suggest(Invocation invocation) {
        String[] args = invocation.arguments();
        if (args.length == 0) {
            return Collections.singletonList("reload");
        }
        if (args.length == 1) {
            return filterPrefix(Collections.singletonList("reload"), args[0]);
        }
        return Collections.emptyList();
    }

    private List<String> filterPrefix(List<String> values, String input) {
        String lower = input.toLowerCase();
        String[] filtered = values.stream()
                .filter(value -> value.toLowerCase().startsWith(lower))
                .toArray(String[]::new);
        return Arrays.asList(filtered);
    }
}
