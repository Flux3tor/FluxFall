package io.github.fluxFall;

import org.bukkit.command.*;
import org.bukkit.entity.Player;

public class FluxFallCommand implements CommandExecutor {

    private final GameManager gameManager;

    public FluxFallCommand(GameManager gameManager) {
        this.gameManager = gameManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {

        if (args.length == 0) {
            sender.sendMessage("§e/fluxfall start");
            return true;
        }

        if (args[0].equalsIgnoreCase("start")) {
            gameManager.startGame();
            return true;
        }

        return true;
    }
}