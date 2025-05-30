package it.polito.extgol;

import jakarta.persistence.Entity;

@Entity
public class Loner extends Cell{

    public Loner(){
        super();
        this.cellType = CellType.LONER;
    }

    public Loner(Coord tileCoord, Tile t, Board b, Game g) {
        super(tileCoord, t, b, g);
        this.cellType = CellType.LONER;
    }

     @Override
    public Boolean evolve(int aliveNeighbors) {
        // Change Mood 
        if (willBeVampire) {
            setMood(CellMood.VAMPIRE);
            willBeVampire = false;
        }
        // Tile effect 
        int modifier = tile.getLifePointModifier();
        this.lifepoints += modifier;

        // Start by assuming the cell retains its current state
        Boolean willLive = this.isAlive;

        // Overpopulation: more than 3 neighbors kills a live cell
        if (aliveNeighbors > 3) {
            willLive = false;
        }
        // Underpopulation: fewer than 1 neighbors kills a live cell
        else if (aliveNeighbors < 1) {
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
        } else if (willLive){
            this.lifepoints=0;
        } 
        // new life condition
         if (this.lifepoints < 0) {
            willLive = false;
        }

        return willLive;
    }
}
