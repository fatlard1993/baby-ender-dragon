# Baby Ender Dragon

<a href="https://fatlard1993.github.io/ender-index/mod/github/fatlard1993/baby-ender-dragon"><img src="https://fatlard1993.github.io/ender-index/badge.svg" alt="Get it on ender index"></a>

The dragon egg hatches. Set it in lava, wait, and raise the dragon: a pet, then a mount, then a flyer, and at last the ender dragon itself, unless you stop it.

![A baby, a young, an adolescent and a young adult ender dragon standing in a row, smallest first: the two small ones with stubby raised wings, the adolescent with its wings folded, the young adult with its wings out](screenshots/hatchlings.jpg)

Killing the dragon leaves you a trophy that does nothing but sit on a shelf and teleport when you touch it. This makes it what it looks like: an egg. Like a dried ghast in water, it needs the right place and some patience, and what comes out of it is yours to bring up.

## What it does

- **A dragon egg with lava against it warms.** Wisps of the End rise off it, thicker as it goes, and it cracks at each quarter. Above the hotbar you're told when it starts, how long is left at each crack, and if it goes cold; touch it to be told again. With [Block Tip](https://github.com/fatlard1993/block-tip), looking at it shows the minutes left and a bar filling. After twenty minutes it hatches a baby dragon in the lava, belonging to whoever is standing by.
- **An egg in lava stays put when you touch it**, where any other jumps away.
- **Lava never burns an egg**, broken out of it or dropped in it: fish it out.
- **Take the lava away from the egg** and it goes cold and starts again. It only warms while somebody is near enough for it to be loaded.
- **A hatchling grows through four stages**, each the ender dragon's own shape and skin in miniature, and then into the ender dragon.
- **A golden dandelion holds it at the stage it is**, as it holds a baby animal. A second one lets it grow again. While it is held, its card in [Block Tip](https://github.com/fatlard1993/block-tip) shows the dandelion and says it won't grow. A crown of them is yours to give it or not, with [Better Companions](https://github.com/fatlard1993/better-companions). The card's upper bar is how far through its stage it is, green while it grows and gold while it is held.
- **From the adolescent on, it takes a saddle**, and the young adult flies.
- **Every dragon leaves an egg.** Not only the first one killed in the End: each dragon after it sets an egg on the portal too, and a dragon dying anywhere else leaves one on the ground beneath it. A dragon you raised can give you the next one.

## Growing up

| Stage | About the size of | Time in the stage | What it does |
|---|---|---|---|
| Baby | a chicken | 20 minutes | follows you, tiny wings flapping, and runs from a fight |
| Young | a wolf | 20 minutes | follows you, bites what bites you |
| Adolescent | a horse | 40 minutes | takes a saddle and a rider, on foot |
| Young adult | a ravager | 60 minutes | takes a saddle, wings out, flies with its rider |
| Adult | the ender dragon | | the ender dragon, owing nobody anything |

Time only counts while the hatchling is loaded and not held by a dandelion. A hatchling whose time comes waits for room to grow.

**The adult is the real thing.** It circles and perches over the place it grew up, as it would over the End's portal, breathes on you, charges you, and breaks blocks as it flies. It remembers nobody. If you want to keep your dragon, give it a golden dandelion before its time is up.

## Raising one

- A hatchling belongs to whoever put its egg in the lava, whoever else is there to see it hatch, even if they have left by then. One nobody is known to have set there takes to the player nearest it, or the first to come close.
- It follows its owner, and one big enough to ride keeps its distance and flies or walks after them, jumping to them only when it is left well behind. Right-clicking it with an empty hand tells it to sit or stand.
- From the young on, it fights whatever hurts its owner, and whatever its owner attacks, but never anybody's pet or horse, nor a creeper. With you on its back it goes where you steer it, and bites them when you bring it close. Told to stay, it stays out of it.
- Hurt, it eats meat to mend: right-click it with any meat, raw or cooked. A better meal mends more.
- Born in lava, it cannot burn and walks on lava as a strider does.
- Chorus plants never stop it. It brushes through them, ridden or not, and leaves them standing.

## Riding

Put a saddle on an adolescent or a young adult, and it wears it, then right-click it to climb on. Only its owner can ride it. Sneak and right-click to tell a saddled one to sit instead.

- **It has to be broken in first.** Until then it won't take your steering: it tears about for a few seconds, turning and leaping, and throws you. Each time it throws you it gets more used to you, and it gives in within five rides, usually sooner. You'll see hearts when it does, and it stays broken in as it grows.

- **On foot**, it goes where you face while you hold forward, and jumps when you jump. Sprint to go faster.
- **A young adult flies.** Jump to take off and to climb. In the air it goes where you look: look down and hold forward to come down. Let go of everything and it hangs in the air, beating its wings. Touch down without holding jump and it walks again. It takes no fall damage, and nor do you.

- **With [Better Companions](https://github.com/fatlard1993/better-companions)**, it steers as a horse does there: left and right turn it, and you can look anywhere while it goes. In the air, look up or down and hold forward to climb or dive.

### With Wild Dragons

With [Wild Dragons](https://github.com/fatlard1993/wild-dragons) installed, the eggs its ember, gilded, chorus and pale dragons leave hatch in lava too. Everything on this page goes for them as it does for the ender dragon, but that each wears its own dragon's colours through every stage, its horns, ridge and tail growing in from nubs, and grows at last into that dragon, wild and owing nobody anything.

### With Follow Me

With [Follow Me](https://github.com/fatlard1993/follow-me) installed, a player riding along behind somebody in the End rides an adolescent dragon, or a young adult when the ride takes to the air, and `/follow as dragon` has them ride as a baby dragon instead. Pandorical draws the dragons.

## For server owners

Server-side, with [Fabric API](https://modrinth.com/mod/fabric-api) and [Pandorical](https://github.com/fatlard1993/pandorical), which is required on the server and on every player's client: Pandorical is what draws a hatchling, from a model built out of the ender dragon's own parts and skin. A server running it turns away a Java game without it.

The egg is the vanilla block, and the adult the vanilla ender dragon, so neither needs anything on the client.

The ride is steered by the server from the keys the rider holds, so it answers at the speed of the connection: crisp on a nearby server, a little behind on a distant one.

**Removing this mod** removes every hatchling. An egg that was warming is a plain dragon egg again, and a grown dragon stays a dragon.

**Removing a mod whose dragons it raises** leaves their hatchlings as they are, in the ender dragon's colours. They grow no further than a young adult until that mod is back, and then they are their own kind again.

### Development

Building, the models and the tests are in [DEVELOPMENT.md](DEVELOPMENT.md).

### License

MIT, see [LICENSE](LICENSE).
