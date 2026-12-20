# dev-libs (build helper branch)

LWJGL 3.3.6 class jars (BSD 3-Clause, https://www.lwjgl.org) for compiling and running the test suites in
environments that cannot reach Maven Central. Not used by the game builds (Gradle downloads LWJGL there).
`git fetch origin dev-libs && git checkout origin/dev-libs -- libs/` drops them into libs/ (git-ignored on main).
