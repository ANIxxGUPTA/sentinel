@description('The location of the resources')
param location string = resourceGroup().location

@description('The name of the App Service Plan')
param appServicePlanName string = 'sentinel-asp'

@description('The name of the Web App')
param webAppName string = 'sentinel-api-${uniqueString(resourceGroup().id)}'

@description('Application Insights name')
param appInsightsName string = 'sentinel-insights'

resource appServicePlan 'Microsoft.Web/serverfarms@2022-09-01' = {
  name: appServicePlanName
  location: location
  sku: {
    name: 'B2'
    tier: 'Basic'
  }
  kind: 'linux'
  properties: {
    reserved: true
  }
}

resource appInsights 'Microsoft.Insights/components@2020-02-02' = {
  name: appInsightsName
  location: location
  kind: 'web'
  properties: {
    Application_Type: 'web'
  }
}

resource webApp 'Microsoft.Web/sites@2022-09-01' = {
  name: webAppName
  location: location
  properties: {
    serverFarmId: appServicePlan.id
    siteConfig: {
      linuxFxVersion: 'JAVA|17-java17'
      appSettings: [
        {
          name: 'APPINSIGHTS_INSTRUMENTATIONKEY'
          value: appInsights.properties.InstrumentationKey
        }
        {
          name: 'APPLICATIONINSIGHTS_CONNECTION_STRING'
          value: appInsights.properties.ConnectionString
        }
        {
          name: 'MONGO_URI'
          value: '__placeholder__'
        }
        {
          name: 'REDIS_HOST'
          value: '__placeholder__'
        }
        {
          name: 'REDIS_PORT'
          value: '__placeholder__'
        }
        {
          name: 'JWT_SECRET'
          value: '__placeholder__'
        }
        {
          name: 'GITHUB_CLIENT_ID'
          value: '__placeholder__'
        }
        {
          name: 'GITHUB_CLIENT_SECRET'
          value: '__placeholder__'
        }
        {
          name: 'FRONTEND_URL'
          value: '__placeholder__'
        }
        {
          name: 'SLACK_WEBHOOK_URL'
          value: '__placeholder__'
        }
        {
          name: 'SENTINEL_ENV'
          value: 'production'
        }
      ]
    }
  }
}
