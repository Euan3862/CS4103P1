PAXOS IMPLEMENTATION RUN GUIDE

# 1. Stable (default)
No message loss, baseline stable behavior.
-java Main | java Main stable

# 2. Contention
More proposers compete at once.
-java Main contention

# 3. Lossy
Moderate message loss (20%) to test retry behavior.
-java Main lossy

# 4. Harsh
High message loss (45%) and less maximum steps, might end without reaching consensus.
-java Main harsh

# 5. High Contention
Many active proposers and short delays between each to increase overlap/interference between rounds,
but showing that consensus may still be reached. No message loss.
-java Main highcontention