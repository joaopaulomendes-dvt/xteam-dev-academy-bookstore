# Bookstore

Basic API using Java 11 and MongoDB.

The bookstore DB is built on MongoDB.

This API manages book inventory in a bookstore. 
List books and Create new ones are some of the supported operations.


## Use docker compose to run the application

```bash
docker-compose up
``` 


# Configure your setup

Before you start it is necessary to configure your models with the Hackathon API Key.
To do that open opencode and execute ```/connect``` command and choose Azure Cognitive Services. It will ask you for your API Key to enable models GPT-5-mini and GPT-5.1-codex-mini. Those are the models that will be used on this challenge.

Alternatively you can set outside the Terminal UI using_

```bash
opencode auth login --provider azure-cognitive-services
opencode models azure-cognitive-services --refresh
```

You will have to configure the resource name provided on your local project file `.opencode/opencode.jsonc` for the azure-cognitive-services provider. The resource name is the name of your Azure Cognitive Services resource.

-----

To configure GitHub MCP create a GitHub PAT (Personal Access Token) and add set it on  your local project  file `.opencode/opencode.jsonc`:

```jsonc
{
  "mcp": {
    "github": {
      "type": "remote",
      "url": "https://api.githubcopilot.com/mcp/",
      "enabled": true,
      "token": "Bearer <YOUR_PERSONAL_ACCESS_TOKEN>"
    }
  }
}
```
