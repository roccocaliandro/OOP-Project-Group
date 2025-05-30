package it.polito.extgol;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;

@Entity
public class Highlander extends Cell{
    @Column
    private int generationCount = 0;

    public Highlander(){
        super();
        this.cellType=CellType.HIGHLANDER;
    }

    public Highlander(Coord tileCoord, Tile t, Board b, Game g) {
        super(tileCoord, t, b, g);
        this.cellType = CellType.HIGHLANDER;
    }

     @Override
    public Boolean evolve(int aliveNeighbors) {
        // Change Mood 
        if (willBeVampire) {
            setMood(CellMood.VAMPIRE);
            willBeVampire = false;
        }
        // Tile effect 
        int modifier = 0;
        if (tile != null) { 
            modifier = tile.getLifePointModifier();
        }
        this.lifepoints += modifier;

        // Start by assuming the cell retains its current state
        Boolean willLive = this.isAlive;

        // Overpopulation: more than 3 neighbors kills a live cell
        if (aliveNeighbors > 3) {
            willLive = false;
        }
        // Underpopulation: fewer than 2 neighbors kills a live cell
        else if (aliveNeighbors < 2) {
            willLive = false;
        }
        // Respawn: exactly 3 neighbors brings a dead cell to life
        else if (!this.isAlive && aliveNeighbors == 3) {
            willLive = true;
        }
        // Otherwise (2 or 3 neighbors on a live cell) nothing changes and willLive
        // remains true

        // Update lifepoints conditions

        // Only live cells
        if (this.isAlive()){ 
            // life situation
            if (willLive){
                this.lifepoints+=1;
            // death situation
            } else {
                this.lifepoints-=1;
            }
            // rebirth situation
        } else if (willLive){ // Dead cell becomes alive
            this.lifepoints=0;
        } 
        // new life condition
         if (this.lifepoints < 0) {
            willLive = false;
        }

        // Highlander specific logic
        if (!willLive) { // If GOL rules + lifepoints condition would make the cell dead
            if (this.isAlive) { // Apply Highlander ability only if the cell was alive
                if (generationCount < 3) {
                    willLive = true; // Highlander survives
                    generationCount++;
                } else {
                    // Ability exhausted, cell dies
                    generationCount = 0;
                }
            } else {
                // already dead
                generationCount = 0;
            }
        } else { // Cell will live based on GOL rules + lifepoints (survived or respawned)
            generationCount = 0; // Reset counter as ability was not needed or cell respawned normally
        }

        return willLive;
    }


    @Override
     public void setType(CellType t) {
        this.cellType=t;
    }

    public int getGenerationCount() { return generationCount; }
    public void setGenerationCount(int count) { this.generationCount = count; }
}
