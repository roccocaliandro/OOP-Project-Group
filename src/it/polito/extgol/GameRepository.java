package it.polito.extgol;

import java.util.Optional;

public class GameRepository extends GenericExtGOLRepository<Game,Long> {

    public GameRepository() {
        super(Game.class);
        
    }

    public Optional<Game> load(Long id){
        Optional<Game> gameOpt = findById(id);
        gameOpt.ifPresent(game -> {
            // Forza caricamento delle generazioni (lazy loading)
            game.getGenerations().size();
            // Forza il caricamento della board e delle tile
            if (game.getBoard() != null)
                game.getBoard().getTiles().size();
        });
        return gameOpt;
        
    }
    



}
